import {
  Fragment, useCallback, useEffect, useMemo, useRef, useState,
  type FormEvent, type PointerEvent, type ReactNode
} from "react";
import { Capacitor } from "@capacitor/core";
import { Geolocation, type Position as DevicePosition } from "@capacitor/geolocation";
import { FirebaseAuthentication } from "@capacitor-firebase/authentication";
import {
  GoogleAuthProvider,
  createUserWithEmailAndPassword,
  deleteUser,
  onAuthStateChanged,
  reauthenticateWithCredential,
  reauthenticateWithPopup,
  signInWithCredential,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
  EmailAuthProvider,
  type User
} from "firebase/auth";
import {
  Timestamp,
  collection,
  deleteDoc,
  doc,
  getDocs,
  onSnapshot,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  updateDoc,
  where,
  writeBatch,
  type Unsubscribe
} from "firebase/firestore";
import {
  AlertTriangle, ArrowLeft, ArrowRight, AtSign, Bell, Check, Eye, EyeOff, Heart, Home, KeyRound,
  Layers, LocateFixed, Lock, LockKeyhole, LogOut, Mail, MapPin, Menu, Moon, MoreVertical,
  Navigation, Plus, Search, Settings, Shield, Siren, Sun, User as UserIcon, UserPlus, Users, X
} from "lucide-react";
import L from "leaflet";
import {
  CircleMarker, MapContainer, Marker, Polyline, TileLayer, Tooltip, useMap
} from "react-leaflet";
import {
  AuthBottomWave, BrandPinLogo, SkylineSilhouette, WelcomeMapIllustration
} from "./components/BrandVisuals";
import { auth, db, isFirebaseConfigured } from "./firebase";
import {
  blockId, connectionId, distanceMeters, formatDistance, formatLastSeen, isShareActive,
  locationCoordinates, sharingId, timestampMillis,
  type AppScreen, type CircleContact, type LiveLocation, type LivePing, type SavedPlace,
  type ShareSettings, type UserProfile
} from "./types";

type AuthMode = "login" | "signup";
type AuthStep = "welcome" | "form";
type DurationOption = "until-off" | "1-hour" | "8-hours";
type PendingIntent =
  | { kind: "share"; contactUid: string }
  | { kind: "ping"; contactUid: string }
  | { kind: "locate" }
  | { kind: "sos" };

interface BeforeInstallPrompt extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed"; platform: string }>;
}

const YOU_PULSE_ICON = L.divIcon({
  className: "avatar-marker-shell",
  html: '<div class="you-pulse-halo"><span class="you-pulse-core"></span></div>',
  iconSize: [0, 0],
  iconAnchor: [0, 0]
});

function escapeHtml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function BrandWordmark({ light = false }: { light?: boolean }) {
  return (
    <span className={`brand-wordmark ${light ? "brand-wordmark-light" : ""}`}>
      <span className="brand-wordmark-here">Here</span>
      <span className="brand-wordmark-iam">I&apos;am</span>
    </span>
  );
}

function GoogleMark() {
  return (
    <svg width="20" height="20" viewBox="0 0 24 24" aria-hidden="true">
      <path fill="#4285F4" d="M23.5 12.27c0-.85-.08-1.67-.22-2.46H12v4.65h6.46a5.53 5.53 0 0 1-2.4 3.63v3.01h3.88c2.27-2.09 3.56-5.17 3.56-8.83Z" />
      <path fill="#34A853" d="M12 24c3.24 0 5.96-1.07 7.95-2.9l-3.88-3.01c-1.08.72-2.46 1.15-4.07 1.15-3.13 0-5.78-2.11-6.73-4.95H1.26v3.1A12 12 0 0 0 12 24Z" />
      <path fill="#FBBC05" d="M5.27 14.29A7.2 7.2 0 0 1 4.9 12c0-.8.14-1.57.37-2.29v-3.1H1.26A12 12 0 0 0 0 12c0 1.94.46 3.77 1.26 5.39l4.01-3.1Z" />
      <path fill="#EA4335" d="M12 4.76c1.76 0 3.34.61 4.58 1.8l3.44-3.44C17.95 1.19 15.24 0 12 0A12 12 0 0 0 1.26 6.61l4.01 3.1c.95-2.84 3.6-4.95 6.73-4.95Z" />
    </svg>
  );
}

function friendlyError(error: unknown): string {
  const code = typeof error === "object" && error && "code" in error
    ? String(error.code)
    : "";
  const message = error instanceof Error ? error.message : "Something went wrong. Please try again.";
  if (code.includes("auth/invalid-credential") || code.includes("auth/wrong-password")) {
    return "That email and password combination didn't match.";
  }
  if (code.includes("auth/email-already-in-use")) return "An account already uses that email.";
  if (code.includes("auth/weak-password")) return "Use a password with at least 6 characters.";
  if (code.includes("auth/popup-closed-by-user")) return "The sign-in window was closed before finishing.";
  if (code.includes("permission-denied")) return "This action isn't allowed. Check your connection and account permissions.";
  if (code.includes("unavailable") || code.includes("network-request-failed")) {
    return "You're offline or the service is unreachable. Please try again when connected.";
  }
  return message;
}

async function getNativeGoogleCredential() {
  const result = await FirebaseAuthentication.signInWithGoogle({ skipNativeAuth: true });
  const idToken = result.credential?.idToken;
  if (!idToken) throw new Error("Google sign-in returned no ID token. Check native Firebase setup.");
  return GoogleAuthProvider.credential(idToken);
}

function locationErrorCode(error: unknown): string {
  if (!error || typeof error !== "object" || !("code" in error)) return "";
  return String(error.code);
}

function locationErrorMessage(error: unknown): string {
  const code = locationErrorCode(error);
  if (code === "1" || code.endsWith("0003")) {
    return "Location permission was denied. You can enable it in your device settings.";
  }
  if (code === "2" || code.endsWith("0002") || code.endsWith("0007") || code.endsWith("0017")) {
    return "GPS couldn't determine your location. Check that Location Services are on, then try again.";
  }
  if (code === "3" || code.endsWith("0010")) {
    return "Finding your location timed out. Please try again.";
  }
  return error instanceof Error ? error.message : "Your location couldn't be retrieved. Please try again.";
}

function Avatar({ profile, size = "normal" }: {
  profile: Pick<UserProfile, "displayName" | "photoURL"> | null;
  size?: "small" | "medium" | "normal" | "large" | "hero";
}) {
  const name = profile?.displayName || "Friend";
  return (
    <span className={`avatar avatar-${size}`} aria-label={`${name}'s avatar`}>
      {profile?.photoURL
        ? <img src={profile.photoURL} alt={name} referrerPolicy="no-referrer" />
        : name.trim().charAt(0).toUpperCase()}
    </span>
  );
}

function timestampFrom(value: LiveLocation["updatedAt"]): number {
  return timestampMillis(value);
}

function MapCamera({ contacts, myPosition, selectedUid, fitVersion, locateVersion, now }: {
  contacts: CircleContact[];
  myPosition: LiveLocation | null;
  selectedUid: string | null;
  fitVersion: number;
  locateVersion: number;
  now: number;
}) {
  const map = useMap();
  const mappedContacts = contacts.filter((contact) =>
    contact.location || (contact.ping && contact.ping.expiresAt.toMillis() > now)
  );
  const selected = mappedContacts.find((contact) => contact.uid === selectedUid);
  const selectedPosition = selected?.location
    || (selected?.ping && selected.ping.expiresAt.toMillis() > now ? selected.ping : null);
  const selectedLat = selectedPosition?.lat;
  const selectedLng = selectedPosition?.lng;
  const didInitialFit = useRef(false);
  const lastFitVersion = useRef(fitVersion);

  useEffect(() => {
    if (selectedLat === undefined || selectedLng === undefined) return;
    map.flyTo([selectedLat, selectedLng], Math.max(map.getZoom(), 14), { duration: 0.8 });
  }, [map, selectedUid, selectedLat, selectedLng]);

  useEffect(() => {
    const shouldFit = fitVersion !== lastFitVersion.current || (!didInitialFit.current && mappedContacts.length + Number(Boolean(myPosition)) > 0);
    if (!shouldFit) return;
    lastFitVersion.current = fitVersion;
    didInitialFit.current = true;
    const points: L.LatLngExpression[] = [];
    if (myPosition) points.push([myPosition.lat, myPosition.lng]);
    mappedContacts.forEach((contact) => {
      if (contact.location) points.push([contact.location.lat, contact.location.lng]);
      else if (contact.ping) points.push([contact.ping.lat, contact.ping.lng]);
    });
    if (points.length > 1) {
      map.fitBounds(L.latLngBounds(points).pad(0.18), { maxZoom: 15, animate: true });
    } else if (points.length === 1) {
      map.flyTo(points[0], 14, { duration: 0.8 });
    }
  }, [map, fitVersion, mappedContacts.length, Boolean(myPosition)]);

  useEffect(() => {
    if (locateVersion === 0 || !myPosition) return;
    map.flyTo([myPosition.lat, myPosition.lng], Math.max(map.getZoom(), 15), { duration: 0.8 });
  }, [map, locateVersion, myPosition?.lat, myPosition?.lng]);

  return null;
}

function AnimatedContactMarker({ contact, now, distance, onSelect }: {
  contact: CircleContact;
  now: number;
  distance: string | null;
  onSelect: () => void;
}) {
  const location = contact.location;
  const [position, setPosition] = useState<[number, number] | null>(
    location ? [location.lat, location.lng] : null
  );

  useEffect(() => {
    if (!location) {
      setPosition(null);
      return;
    }
    const destination: [number, number] = [location.lat, location.lng];
    if (!position) {
      setPosition(destination);
      return;
    }
    if (position[0] === destination[0] && position[1] === destination[1]) return;

    const start: [number, number] = position;
    const startTime = performance.now();
    let frame = 0;
    const animate = (time: number) => {
      const progress = Math.min(1, (time - startTime) / 1000);
      const eased = 1 - (1 - progress) ** 3;
      setPosition([
        start[0] + (destination[0] - start[0]) * eased,
        start[1] + (destination[1] - start[1]) * eased
      ]);
      if (progress < 1) frame = requestAnimationFrame(animate);
    };
    frame = requestAnimationFrame(animate);
    return () => cancelAnimationFrame(frame);
    // Keep the interpolated position as the next animation's starting point.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [location?.lat, location?.lng]);

  const displayName = contact.profile?.displayName || "Friend";
  const shortName = displayName.trim().split(/\s+/)[0] || displayName;
  const photo = contact.profile?.photoURL && contact.profile.photoURL.startsWith("https://")
    ? contact.profile.photoURL
    : null;
  const isSos = Boolean(contact.sharingWithMe?.sos);
  const isLive = now - timestampFrom(location?.updatedAt ?? null) < 30_000;

  const markerIcon = useMemo(() => {
    const safeName = escapeHtml(shortName);
    const safeInitial = escapeHtml(displayName.trim().charAt(0).toUpperCase() || "F");
    const avatarBody = photo
      ? `<img src="${escapeHtml(photo)}" alt="${safeName}" referrerpolicy="no-referrer" />`
      : safeInitial;
    const labelText = isSos ? `${safeName} · SOS` : safeName;
    return L.divIcon({
      className: "avatar-marker-shell",
      html: `<div class="avatar-pin-marker"><span class="avatar-pin-ring ${isSos ? "avatar-pin-ring-sos" : ""}">${avatarBody}</span><span class="avatar-pin-name">${labelText}</span></div>`,
      iconSize: [0, 0],
      iconAnchor: [0, 0]
    });
  }, [shortName, displayName, photo, isSos]);

  if (!position || !contact.profile) return null;

  return (
    <Marker
      position={position}
      icon={markerIcon}
      eventHandlers={{ click: onSelect }}
    >
      <Tooltip direction="top" offset={[0, -34]} className="person-tooltip">
        <span className="tooltip-inner">
          <span>
            {displayName} · {isLive ? "Live" : formatLastSeen(location?.updatedAt ?? null)}
            {distance ? ` · ${distance}` : ""}
          </span>
        </span>
      </Tooltip>
    </Marker>
  );
}

function LiveMap({ contacts, myPosition, myPositionIsShared, selectedUid, now, fitVersion, locateVersion, onSelect }: {
  contacts: CircleContact[];
  myPosition: LiveLocation | null;
  myPositionIsShared: boolean;
  selectedUid: string | null;
  now: number;
  fitVersion: number;
  locateVersion: number;
  onSelect: (uid: string) => void;
}) {
  const positions = contacts.filter((contact) => contact.location);
  return (
    <MapContainer
      className="live-map"
      center={[20, 0]}
      zoom={2}
      minZoom={2}
      maxZoom={19}
      zoomControl={false}
      scrollWheelZoom
      preferCanvas
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        maxZoom={19}
      />
      <MapCamera contacts={contacts} myPosition={myPosition} selectedUid={selectedUid} fitVersion={fitVersion} locateVersion={locateVersion} now={now} />
      {myPosition && (
        <Marker position={[myPosition.lat, myPosition.lng]} icon={YOU_PULSE_ICON}>
          <Tooltip direction="top" offset={[0, -16]} className="person-tooltip">
            <span className="tooltip-inner">
              You · {myPositionIsShared ? "Sharing location" : "Only visible to you"}
            </span>
          </Tooltip>
        </Marker>
      )}
      {positions.map((contact) => {
        const distance = myPosition && contact.location
          ? formatDistance(distanceMeters(myPosition, contact.location))
          : null;
        const trail = contact.trail;
        return (
          <Fragment key={contact.uid}>
            {trail.slice(1).map((point, index) => (
              <Polyline
                key={`${contact.uid}-trail-${index}`}
                positions={[trail[index], point]}
                pathOptions={{ color: "#0b6ef6", opacity: 0.16 + ((index + 1) / trail.length) * 0.65, weight: 4, lineCap: "round" }}
              />
            ))}
            <AnimatedContactMarker
              contact={contact}
              now={now}
              distance={distance}
              onSelect={() => onSelect(contact.uid)}
            />
          </Fragment>
        );
      })}
      {contacts.filter((contact) => contact.ping && contact.ping.expiresAt.toMillis() > now).map((contact) => (
        <CircleMarker
          key={`${contact.uid}-ping`}
          center={[contact.ping!.lat, contact.ping!.lng]}
          radius={14}
          pathOptions={{ color: "#fff", weight: 3, fillColor: "#f49a31", fillOpacity: 0.92 }}
        >
          <Tooltip permanent direction="top" className="person-tooltip">
            <span className="tooltip-inner"><MapPin size={14} /><span>{contact.profile?.displayName || "Friend"} · I&apos;m here</span></span>
          </Tooltip>
        </CircleMarker>
      ))}
    </MapContainer>
  );
}

function AuthPage({ mode, setMode, onLogin, onSignup, onGoogle, busy, error }: {
  mode: AuthMode;
  setMode: (mode: AuthMode) => void;
  onLogin: (email: string, password: string) => Promise<void>;
  onSignup: (name: string, username: string, email: string, password: string) => Promise<void>;
  onGoogle: () => Promise<void>;
  busy: boolean;
  error: string;
}) {
  const [step, setStep] = useState<AuthStep>("welcome");
  const [name, setName] = useState("");
  const [username, setUsername] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirm, setShowConfirm] = useState(false);
  const [localError, setLocalError] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    setLocalError("");
    if (mode === "signup") {
      if (password !== confirmPassword) {
        setLocalError("Passwords do not match.");
        return;
      }
      await onSignup(name.trim(), username.trim(), email.trim(), password);
    } else {
      await onLogin(email.trim(), password);
    }
  }

  function openForm(nextMode: AuthMode) {
    setMode(nextMode);
    setLocalError("");
    setStep("form");
  }

  const shownError = localError || error;

  return (
    <main className="auth-page">
      <section className="auth-shell" data-mobile-step={step}>
        {/* Screen 1: Welcome Showcase */}
        <div className="auth-welcome-pane">
          <div className="auth-welcome-hero">
            <BrandPinLogo size={84} />
            <BrandWordmark />
            <p className="auth-tagline">Find. Connect. Stay Close.</p>
            <WelcomeMapIllustration />
          </div>

          <div className="auth-welcome-actions">
            <button type="button" className="button button-primary" onClick={() => openForm("login")}>
              Log In <ArrowRight size={17} />
            </button>
            <button type="button" className="button button-outline-blue" onClick={() => openForm("signup")}>
              Sign Up
            </button>
            <div className="divider"><span>or</span></div>
            <div className="social-circle-row">
              <button
                type="button"
                className="google-g-circle"
                onClick={() => void onGoogle()}
                disabled={busy}
                aria-label="Continue with Google"
                title="Continue with Google"
              >
                <GoogleMark />
              </button>
            </div>
          </div>

          <p className="auth-welcome-footer">
            Stay connected with the people you love.<br />
            Nothing is shared until you choose.
          </p>
        </div>

        {/* Screen 2: Auth Form */}
        <div className="auth-form-pane">
          <button
            type="button"
            className="auth-back-button"
            aria-label="Back to welcome"
            onClick={() => { setStep("welcome"); setLocalError(""); }}
          >
            <ArrowLeft size={22} />
          </button>

          <div className="auth-form-brand">
            <BrandPinLogo size={64} />
            <BrandWordmark />
            <h1>{mode === "signup" ? "Create your account" : "Welcome back"}</h1>
          </div>

          {shownError && <div className="form-error" role="alert"><AlertTriangle size={16} />{shownError}</div>}

          <form onSubmit={submit} className="auth-fields">
            {mode === "signup" && (
              <>
                <div className="input-group">
                  <UserIcon size={18} className="input-group-icon" />
                  <input
                    aria-label="Full Name"
                    autoComplete="name"
                    required
                    maxLength={60}
                    value={name}
                    onChange={(event) => setName(event.target.value)}
                    placeholder="Full Name"
                  />
                </div>
                <div className="input-group">
                  <AtSign size={18} className="input-group-icon" />
                  <input
                    aria-label="Username"
                    autoComplete="username"
                    required
                    minLength={3}
                    maxLength={24}
                    pattern="[A-Za-z0-9_]+"
                    value={username}
                    onChange={(event) => setUsername(event.target.value.replace(/[^A-Za-z0-9_]/g, "").toLowerCase())}
                    placeholder="Username"
                  />
                </div>
                <p className="input-hint">3–24 letters, numbers, or underscores</p>
              </>
            )}

            <div className="input-group">
              <Mail size={18} className="input-group-icon" />
              <input
                aria-label="Email Address"
                type="email"
                autoComplete="email"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="Email Address"
              />
            </div>

            <div className="input-group">
              <Lock size={18} className="input-group-icon" />
              <input
                aria-label="Password"
                type={showPassword ? "text" : "password"}
                autoComplete={mode === "signup" ? "new-password" : "current-password"}
                minLength={6}
                required
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                placeholder="Password"
              />
              <button
                type="button"
                className="input-eye-btn"
                aria-label={showPassword ? "Hide password" : "Show password"}
                onClick={() => setShowPassword((value) => !value)}
              >
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>

            {mode === "signup" && (
              <div className="input-group">
                <Lock size={18} className="input-group-icon" />
                <input
                  aria-label="Confirm Password"
                  type={showConfirm ? "text" : "password"}
                  autoComplete="new-password"
                  minLength={6}
                  required
                  value={confirmPassword}
                  onChange={(event) => setConfirmPassword(event.target.value)}
                  placeholder="Confirm Password"
                />
                <button
                  type="button"
                  className="input-eye-btn"
                  aria-label={showConfirm ? "Hide confirm password" : "Show confirm password"}
                  onClick={() => setShowConfirm((value) => !value)}
                >
                  {showConfirm ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            )}

            <button className="button button-primary auth-submit" disabled={busy} type="submit">
              {busy ? "Please wait…" : mode === "signup" ? "Sign Up" : "Log In"}
            </button>
          </form>

          <div className="divider"><span>or</span></div>

          <button type="button" className="google-pill-button" onClick={() => void onGoogle()} disabled={busy}>
            <GoogleMark />
            <span>Continue with Google</span>
          </button>

          <p className="auth-switch">
            {mode === "signup" ? "Already have an account?" : "New to HereI'am?"}{" "}
            <button type="button" onClick={() => { setMode(mode === "signup" ? "login" : "signup"); setLocalError(""); }}>
              {mode === "signup" ? "Log In" : "Sign Up"}
            </button>
          </p>

          <AuthBottomWave />
        </div>
      </section>
    </main>
  );
}

function ProfileSetup({ user, onSave, busy, error }: {
  user: User;
  onSave: (name: string, username: string) => Promise<void>;
  busy: boolean;
  error: string;
}) {
  const [name, setName] = useState(user.displayName || "");
  const [username, setUsername] = useState("");

  async function submit(event: FormEvent) {
    event.preventDefault();
    await onSave(name.trim(), username.trim().toLowerCase());
  }

  return (
    <main className="auth-page">
      <form className="profile-setup-card" onSubmit={submit}>
        <div className="logo-mark"><BrandPinLogo size={38} /></div>
        <p className="eyebrow">One Last Step</p>
        <h1>Make it yours.</h1>
        <p className="muted">Choose the display name and username your trusted circle will see.</p>
        {error && <div className="form-error" role="alert"><AlertTriangle size={16} />{error}</div>}
        <label>Display name<input required maxLength={60} value={name} onChange={(event) => setName(event.target.value)} /></label>
        <label>Unique username<input required minLength={3} maxLength={24} pattern="[A-Za-z0-9_]+" value={username} onChange={(event) => setUsername(event.target.value.replace(/[^A-Za-z0-9_]/g, "").toLowerCase())} placeholder="your_name" /></label>
        <button className="button button-primary" disabled={busy}>Save profile <ArrowRight size={16} /></button>
      </form>
    </main>
  );
}

function SetupRequired() {
  return (
    <main className="auth-page">
      <section className="profile-setup-card">
        <div className="logo-mark"><BrandPinLogo size={38} /></div>
        <p className="eyebrow">Firebase Setup</p>
        <h1>Connect your project.</h1>
        <p className="muted">Add your Firebase web app settings to <code>.env.local</code>, then restart the dev server.</p>
        <pre className="env-preview">VITE_FIREBASE_API_KEY=…{"\n"}VITE_FIREBASE_AUTH_DOMAIN=…{"\n"}VITE_FIREBASE_PROJECT_ID=…{"\n"}VITE_FIREBASE_APP_ID=…</pre>
        <p className="muted">Follow the Firebase setup checklist in <strong>README.md</strong>. No location is accessed before setup or consent.</p>
      </section>
    </main>
  );
}

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [authLoading, setAuthLoading] = useState(true);
  const [profileLoading, setProfileLoading] = useState(false);
  const [connectionsLoading, setConnectionsLoading] = useState(false);
  const [contactUids, setContactUids] = useState<string[]>([]);
  const [contacts, setContacts] = useState<CircleContact[]>([]);
  const [screen, setScreen] = useState<AppScreen>(() =>
    new URLSearchParams(location.search).has("join") ? "invite" : "map"
  );
  const [authMode, setAuthMode] = useState<AuthMode>("login");
  const [busy, setBusy] = useState(false);
  const [formError, setFormError] = useState("");
  const [toast, setToast] = useState("");
  const [selectedUid, setSelectedUid] = useState<string | null>(null);
  const [detailUid, setDetailUid] = useState<string | null>(null);
  const [search, setSearch] = useState("");
  const [shareDuration, setShareDuration] = useState<DurationOption>("until-off");
  const [pendingIntent, setPendingIntent] = useState<PendingIntent | null>(null);
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem("hereiam-dark") === "true");
  const [now, setNow] = useState(Date.now());
  const [online, setOnline] = useState(navigator.onLine);
  const [myPosition, setMyPosition] = useState<LiveLocation | null>(null);
  const [localPosition, setLocalPosition] = useState<LiveLocation | null>(null);
  const [places, setPlaces] = useState<SavedPlace[]>(() => {
    try { return JSON.parse(localStorage.getItem("hereiam-places") || "[]") as SavedPlace[]; }
    catch { return []; }
  });
  const [arrivalAlerts, setArrivalAlerts] = useState(() => localStorage.getItem("hereiam-arrivals") === "true");
  const [newPlace, setNewPlace] = useState({ name: "", lat: "", lng: "" });
  const [displayNameEdit, setDisplayNameEdit] = useState<string | null>(null);
  const [joinCode, setJoinCode] = useState(new URLSearchParams(location.search).get("join") || "");
  const [createdInvite, setCreatedInvite] = useState("");
  const [installPrompt, setInstallPrompt] = useState<BeforeInstallPrompt | null>(null);
  const [sheetExpanded, setSheetExpanded] = useState(false);
  const [fitVersion, setFitVersion] = useState(0);
  const [locateVersion, setLocateVersion] = useState(0);
  const [deleteDialogOpen, setDeleteDialogOpen] = useState(false);
  const [deletePassword, setDeletePassword] = useState("");
  const [isOfflineBannerDismissed, setIsOfflineBannerDismissed] = useState(false);
  const toastTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const alertedPlaces = useRef(new Set<string>());
  const dragStart = useRef<number | null>(null);
  const ignoreNextSheetClick = useRef(false);

  const showMessage = useCallback((message: string) => {
    setToast(message);
    if (toastTimer.current) clearTimeout(toastTimer.current);
    toastTimer.current = setTimeout(() => setToast(""), 5000);
  }, []);

  const mergeContact = useCallback((
    uid: string,
    patch: Partial<CircleContact> | ((current: CircleContact) => Partial<CircleContact>)
  ) => {
    setContacts((previous) => {
      const index = previous.findIndex((contact) => contact.uid === uid);
      const base: CircleContact = index >= 0
        ? previous[index]
        : { uid, profile: null, sharingWithMe: null, sharingWithThem: null, location: null, ping: null, trail: [] };
      const update = typeof patch === "function" ? patch(base) : patch;
      const updated = { ...base, ...update };
      if (index < 0) return [...previous, updated].sort((a, b) => (a.profile?.displayName || "").localeCompare(b.profile?.displayName || ""));
      return previous.map((contact, itemIndex) => itemIndex === index ? updated : contact)
        .sort((a, b) => (a.profile?.displayName || "").localeCompare(b.profile?.displayName || ""));
    });
  }, []);

  useEffect(() => {
    if (!isFirebaseConfigured) {
      setAuthLoading(false);
      return;
    }
    return onAuthStateChanged(auth, (nextUser) => {
      setUser(nextUser);
      setProfile(null);
      setContactUids([]);
      setContacts([]);
      setAuthLoading(false);
    }, (error) => {
      setAuthLoading(false);
      showMessage(friendlyError(error));
    });
  }, [showMessage]);

  useEffect(() => {
    const listener = () => setOnline(navigator.onLine);
    window.addEventListener("online", listener);
    window.addEventListener("offline", listener);
    const timer = window.setInterval(() => setNow(Date.now()), 15_000);
    return () => {
      window.removeEventListener("online", listener);
      window.removeEventListener("offline", listener);
      clearInterval(timer);
    };
  }, []);

  useEffect(() => {
    const handler = (event: Event) => {
      event.preventDefault();
      setInstallPrompt(event as BeforeInstallPrompt);
    };
    window.addEventListener("beforeinstallprompt", handler);
    return () => window.removeEventListener("beforeinstallprompt", handler);
  }, []);

  useEffect(() => {
    document.documentElement.classList.toggle("dark", darkMode);
    localStorage.setItem("hereiam-dark", String(darkMode));
  }, [darkMode]);

  useEffect(() => {
    localStorage.setItem("hereiam-places", JSON.stringify(places));
  }, [places]);

  useEffect(() => {
    localStorage.setItem("hereiam-arrivals", String(arrivalAlerts));
  }, [arrivalAlerts]);

  useEffect(() => {
    if (!user) {
      setProfile(null);
      return;
    }
    setProfileLoading(true);
    return onSnapshot(doc(db, "users", user.uid), (snapshot) => {
      setProfile(snapshot.exists() ? snapshot.data() as UserProfile : null);
      setProfileLoading(false);
    }, (error) => {
      setProfileLoading(false);
      showMessage(friendlyError(error));
    });
  }, [user, showMessage]);

  useEffect(() => {
    if (!user || !profile) {
      setContactUids([]);
      setConnectionsLoading(false);
      return;
    }
    setConnectionsLoading(true);
    const contactsQuery = query(collection(db, "connections"), where("userIds", "array-contains", user.uid));
    return onSnapshot(contactsQuery, (snapshot) => {
      const ids = snapshot.docs
        .map((item) => (item.data().userIds as string[]).find((uid) => uid !== user.uid))
        .filter((uid): uid is string => Boolean(uid));
      setContactUids([...new Set(ids)]);
      setConnectionsLoading(false);
    }, (error) => {
      setConnectionsLoading(false);
      showMessage(friendlyError(error));
    });
  }, [user, profile, showMessage]);

  useEffect(() => {
    if (!user || !profile || contactUids.length === 0) {
      setContacts([]);
      return;
    }
    const unsubscribers: Unsubscribe[] = [];
    contactUids.forEach((contactUid) => {
      let inboundShare: ShareSettings | null = null;
      let contactPaused = true;
      let contactDisplayName = "a contact";
      let locationUnsubscribe: Unsubscribe | null = null;
      let expiryTimer: ReturnType<typeof setTimeout> | null = null;
      const stopLocationListener = () => {
        locationUnsubscribe?.();
        locationUnsubscribe = null;
        mergeContact(contactUid, { location: null, trail: [] });
      };
      const syncLocationListener = () => {
        if (expiryTimer) clearTimeout(expiryTimer);
        const enabled = isShareActive(inboundShare) && !contactPaused;
        if (!enabled) {
          stopLocationListener();
          return;
        }
        if (inboundShare?.expiresAt) {
          const delay = Math.max(0, inboundShare.expiresAt.toMillis() - Date.now() + 50);
          expiryTimer = setTimeout(syncLocationListener, delay);
        }
        if (locationUnsubscribe) return;
        locationUnsubscribe = onSnapshot(doc(db, "locations", contactUid), (snapshot) => {
          if (!snapshot.exists()) {
            mergeContact(contactUid, { location: null, trail: [] });
            return;
          }
          const location = snapshot.data() as LiveLocation;
          mergeContact(contactUid, (currentContact) => {
            const previous = currentContact.location;
            const previousTrail = currentContact.trail;
            const moved = previous && distanceMeters(previous, location) >= 1;
            const trail = moved
              ? [...previousTrail, [location.lat, location.lng] as [number, number]].slice(-10)
              : previousTrail.length ? previousTrail : [[location.lat, location.lng] as [number, number]];
            return { location, trail };
          });
        }, (error) => {
          locationUnsubscribe?.();
          locationUnsubscribe = null;
          mergeContact(contactUid, { location: null, trail: [] });
          showMessage(`Couldn't read ${contactDisplayName}'s location. ${friendlyError(error)}`);
        });
      };

      unsubscribers.push(() => {
        if (expiryTimer) clearTimeout(expiryTimer);
        locationUnsubscribe?.();
      });
      unsubscribers.push(onSnapshot(doc(db, "users", contactUid), (snapshot) => {
        const contactProfile = snapshot.exists() ? snapshot.data() as UserProfile : null;
        contactPaused = contactProfile?.sharingPaused !== false;
        contactDisplayName = contactProfile?.displayName || "a contact";
        mergeContact(contactUid, { profile: contactProfile });
        syncLocationListener();
      }, (error) => showMessage(friendlyError(error))));
      unsubscribers.push(onSnapshot(doc(db, "sharing", sharingId(contactUid, user.uid)), (snapshot) => {
        inboundShare = snapshot.exists() ? snapshot.data() as ShareSettings : null;
        mergeContact(contactUid, { sharingWithMe: inboundShare });
        syncLocationListener();
      }, (error) => showMessage(friendlyError(error))));
      unsubscribers.push(onSnapshot(doc(db, "sharing", sharingId(user.uid, contactUid)), (snapshot) => {
        mergeContact(contactUid, { sharingWithThem: snapshot.exists() ? snapshot.data() as ShareSettings : null });
      }, (error) => showMessage(friendlyError(error))));
      unsubscribers.push(onSnapshot(doc(db, "pings", sharingId(contactUid, user.uid)), (snapshot) => {
        if (!snapshot.exists()) {
          mergeContact(contactUid, { ping: null });
          return;
        }
        const ping = snapshot.data() as LivePing;
        mergeContact(contactUid, { ping: ping.expiresAt.toMillis() > Date.now() ? ping : null });
      }, (error) => showMessage(friendlyError(error))));
    });
    return () => unsubscribers.forEach((unsubscribe) => unsubscribe());
    // Contacts' last coordinates are read inside listener callbacks; only IDs recreate listeners.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user?.uid, contactUids.join("|"), mergeContact, showMessage]);

  const activeOutgoing = useMemo(
    () => contacts.filter((contact) => isShareActive(contact.sharingWithThem, now)),
    [contacts, now]
  );
  const activeOutgoingRef = useRef<CircleContact[]>(activeOutgoing);
  activeOutgoingRef.current = activeOutgoing;
  const activeOutgoingKey = activeOutgoing.map((contact) => contact.uid).sort().join("|");
  const outgoingExpiryKey = contacts
    .map((contact) => contact.sharingWithThem?.expiresAt?.toMillis())
    .filter((expiry): expiry is number => typeof expiry === "number")
    .sort((first, second) => first - second)
    .join("|");

  useEffect(() => {
    const nextExpiry = outgoingExpiryKey.split("|").map(Number).find((expiry) => expiry > Date.now());
    if (nextExpiry === undefined) return;
    const timer = setTimeout(() => setNow(Date.now()), Math.max(0, nextExpiry - Date.now() + 50));
    return () => clearTimeout(timer);
  }, [outgoingExpiryKey]);

  useEffect(() => {
    if (!user || !profile || profile.sharingPaused || activeOutgoing.length === 0) return;
    if (!Capacitor.isNativePlatform() && !navigator.geolocation) {
      showMessage("Location sharing needs a browser with location support.");
      return;
    }
    let previous: LiveLocation | null = null;
    let lastSentAt = 0;
    let disposed = false;
    let browserWatchId: number | null = null;
    let nativeWatchId: string | null = null;
    const locationRef = doc(db, "locations", user.uid);
    const navigatorWithBattery = navigator as Navigator & {
      getBattery?: () => Promise<{ level: number }>;
    };
    const batteryPromise = navigatorWithBattery.getBattery
      ? navigatorWithBattery.getBattery().then((battery) => battery.level).catch(() => null)
      : Promise.resolve(null);

    const onPosition = async (position: GeolocationPosition | DevicePosition) => {
      if (disposed) return;
      const next = locationCoordinates(position);
      const battery = await batteryPromise;
      if (disposed) return;
      next.battery = battery;
      setMyPosition(next);
      const elapsed = Date.now() - lastSentAt;
      const moved = previous ? distanceMeters(previous, next) >= 10 : true;
      if (previous && !moved && elapsed < 5_000) return;

      previous = next;
      lastSentAt = Date.now();
      try {
        const currentOutgoing = activeOutgoingRef.current;
        const expiryDates = currentOutgoing
          .map((contact) => contact.sharingWithThem?.expiresAt?.toMillis())
          .filter((expiry): expiry is number => typeof expiry === "number");
        const locationExpiry = currentOutgoing.length > 0 && expiryDates.length === currentOutgoing.length
          ? Timestamp.fromMillis(Math.max(...expiryDates))
          : null;
        await setDoc(locationRef, {
          lat: next.lat,
          lng: next.lng,
          accuracy: next.accuracy,
          speed: next.speed,
          heading: next.heading,
          battery: next.battery,
          expiresAt: locationExpiry,
          updatedAt: serverTimestamp()
        });
      } catch (error) {
        showMessage(`Location update couldn't be sent. ${friendlyError(error)}`);
      }
    };
    const onLocationError = async (error: unknown) => {
      const code = locationErrorCode(error);
      if (code === "1" || code.endsWith("0003")) {
        showMessage("Location permission was revoked. Sharing has been paused and your stored location cleared.");
        try {
          const batch = writeBatch(db);
          batch.update(doc(db, "users", user.uid), { sharingPaused: true, updatedAt: serverTimestamp() });
          batch.delete(locationRef);
          await batch.commit();
        } catch (writeError) {
          showMessage(`Couldn't pause sharing after permission was revoked. ${friendlyError(writeError)}`);
        }
      } else if (code === "2" || code.endsWith("0002") || code.endsWith("0007") || code.endsWith("0017")) {
        showMessage("GPS is temporarily unavailable. Check that Location Services are on; we'll keep trying.");
      } else if (code === "3" || code.endsWith("0010")) {
        showMessage("Finding your location timed out. We'll keep trying.");
      } else {
        showMessage(`Location updates couldn't start. ${locationErrorMessage(error)}`);
      }
    };

    if (Capacitor.isNativePlatform()) {
      void Geolocation.watchPosition({
        enableHighAccuracy: true,
        maximumAge: 2_000,
        timeout: 15_000,
        interval: 1_000,
        minimumUpdateInterval: 1_000
      }, (position, error) => {
        if (error) {
          void onLocationError(error);
        } else if (position) {
          void onPosition(position);
        }
      }).then((watchId) => {
        if (disposed) {
          void Geolocation.clearWatch({ id: watchId }).catch((error: unknown) => {
            showMessage(`Couldn't stop native location updates. ${friendlyError(error)}`);
          });
        } else {
          nativeWatchId = watchId;
        }
      }).catch((error: unknown) => {
        if (!disposed) void onLocationError(error);
      });
    } else {
      browserWatchId = navigator.geolocation.watchPosition(
        (position) => void onPosition(position),
        (error) => void onLocationError(error),
        { enableHighAccuracy: true, maximumAge: 2_000, timeout: 15_000 }
      );
    }

    return () => {
      disposed = true;
      if (browserWatchId !== null) navigator.geolocation.clearWatch(browserWatchId);
      if (nativeWatchId) {
        void Geolocation.clearWatch({ id: nativeWatchId }).catch((error: unknown) => {
          showMessage(`Couldn't stop native location updates. ${friendlyError(error)}`);
        });
      }
      void deleteDoc(locationRef).catch((error: unknown) => showMessage(`Couldn't clear your stored location. ${friendlyError(error)}`));
      setMyPosition(null);
    };
  }, [user?.uid, profile?.sharingPaused, activeOutgoingKey, showMessage]);

  useEffect(() => {
    if (!arrivalAlerts) return;
    contacts.forEach((contact) => {
      if (!contact.location) return;
      places.forEach((place) => {
        const key = `${contact.uid}:${place.id}`;
        const isInside = distanceMeters(contact.location!, place) <= place.radius;
        if (isInside && !alertedPlaces.current.has(key)) {
          alertedPlaces.current.add(key);
          showMessage(`${contact.profile?.displayName || "Someone"} arrived near ${place.name}.`);
          if ("Notification" in window && Notification.permission === "granted") {
            new Notification("HereI'am arrival alert", { body: `${contact.profile?.displayName || "Someone"} arrived near ${place.name}.` });
          }
        } else if (!isInside) {
          alertedPlaces.current.delete(key);
        }
      });
    });
  }, [arrivalAlerts, contacts, places, showMessage]);

  async function createProfile(currentUser: User, displayName: string, username: string) {
    const normalized = username.toLowerCase();
    if (!/^[a-z0-9_]{3,24}$/.test(normalized)) {
      throw new Error("Username must be 3–24 characters and use only letters, numbers, or underscores.");
    }
    const userRef = doc(db, "users", currentUser.uid);
    const usernameRef = doc(db, "usernames", normalized);
    await runTransaction(db, async (transaction) => {
      const currentProfile = await transaction.get(userRef);
      if (currentProfile.exists()) return;
      const existingUsername = await transaction.get(usernameRef);
      if (existingUsername.exists()) throw new Error("That username is already taken. Try another one.");
      transaction.set(userRef, {
        displayName: displayName.trim(),
        username: normalized,
        photoURL: currentUser.photoURL || null,
        sharingPaused: false,
        createdAt: serverTimestamp()
      });
      transaction.set(usernameRef, { uid: currentUser.uid, username: normalized });
    });
  }

  async function handleLogin(email: string, password: string) {
    setBusy(true);
    setFormError("");
    try {
      await signInWithEmailAndPassword(auth, email, password);
    } catch (error) {
      setFormError(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  async function handleSignup(name: string, username: string, email: string, password: string) {
    if (!name || !username) {
      setFormError("Add your display name and a username to continue.");
      return;
    }
    setBusy(true);
    setFormError("");
    try {
      const credential = await createUserWithEmailAndPassword(auth, email, password);
      await createProfile(credential.user, name, username);
    } catch (error) {
      setFormError(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  async function handleGoogle() {
    setBusy(true);
    setFormError("");
    try {
      if (Capacitor.isNativePlatform()) {
        await signInWithCredential(auth, await getNativeGoogleCredential());
      } else {
        await signInWithPopup(auth, new GoogleAuthProvider());
      }
    } catch (error) {
      setFormError(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  async function handleProfileSave(name: string, username: string) {
    if (!user) return;
    setBusy(true);
    setFormError("");
    try {
      await createProfile(user, name, username);
    } catch (error) {
      setFormError(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  function getCurrentLocation(): Promise<LiveLocation> {
    if (Capacitor.isNativePlatform()) {
      return Geolocation.getCurrentPosition({
        enableHighAccuracy: true,
        maximumAge: 0,
        timeout: 20_000
      }).then(locationCoordinates).catch((error: unknown) => {
        throw new Error(locationErrorMessage(error));
      });
    }
    if (!navigator.geolocation) return Promise.reject(new Error("This browser doesn't support location."));
    return new Promise((resolve, reject) => {
      navigator.geolocation.getCurrentPosition(
        (position) => resolve(locationCoordinates(position)),
        (error) => reject(new Error(locationErrorMessage(error))),
        { enableHighAccuracy: true, maximumAge: 0, timeout: 20_000 }
      );
    });
  }

  async function continueLocationConsent() {
    if (!user || !pendingIntent) return;
    const intent = pendingIntent;
    setBusy(true);
    setPendingIntent(null);
    try {
      const position = await getCurrentLocation();
      if (intent.kind === "locate") {
        setLocalPosition(position);
        setSelectedUid(null);
        setLocateVersion((version) => version + 1);
        showMessage("Map centered on your location. It is only visible to you.");
        return;
      }
      setMyPosition(position);
      if (intent.kind === "share") {
        const contact = contacts.find((item) => item.uid === intent.contactUid);
        const duration = shareDuration === "until-off" ? null : shareDuration === "1-hour" ? 1 : 8;
        const expiresAt = duration ? Timestamp.fromDate(new Date(Date.now() + duration * 60 * 60 * 1000)) : null;
        await setDoc(doc(db, "sharing", sharingId(user.uid, intent.contactUid)), {
          ownerUid: user.uid,
          viewerUid: intent.contactUid,
          enabled: true,
          expiresAt,
          sos: false,
          updatedAt: serverTimestamp()
        });
        showMessage(`Your location is now shared with ${contact?.profile?.displayName || "your contact"}${duration ? ` for ${duration} hour${duration === 1 ? "" : "s"}` : " until you turn it off"}.`);
      } else if (intent.kind === "ping") {
        const pingRef = doc(db, "pings", sharingId(user.uid, intent.contactUid));
        const expiresAt = Timestamp.fromDate(new Date(Date.now() + 5 * 60_000));
        await setDoc(pingRef, {
          ownerUid: user.uid,
          viewerUid: intent.contactUid,
          lat: position.lat,
          lng: position.lng,
          accuracy: position.accuracy,
          speed: position.speed,
          heading: position.heading,
          battery: position.battery,
          createdAt: serverTimestamp(),
          expiresAt
        });
        showMessage("Your one-time “I'm here” location was sent. It expires in 5 minutes.");
      } else {
        const batch = writeBatch(db);
        const expiresAt = Timestamp.fromDate(new Date(Date.now() + 60 * 60_000));
        if (profile?.sharingPaused) {
          batch.update(doc(db, "users", user.uid), { sharingPaused: false, updatedAt: serverTimestamp() });
        }
        contacts.forEach((contact) => {
          batch.set(doc(db, "sharing", sharingId(user.uid, contact.uid)), {
            ownerUid: user.uid,
            viewerUid: contact.uid,
            enabled: true,
            expiresAt,
            sos: true,
            updatedAt: serverTimestamp()
          });
        });
        await batch.commit();
        showMessage("SOS is on. Your live location is shared with your circle for one hour.");
      }
    } catch (error) {
      showMessage(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  async function toggleShare(contact: CircleContact, enabled: boolean) {
    if (!user) return;
    if (enabled) {
      setPendingIntent({ kind: "share", contactUid: contact.uid });
      return;
    }
    try {
      await setDoc(doc(db, "sharing", sharingId(user.uid, contact.uid)), {
        ownerUid: user.uid,
        viewerUid: contact.uid,
        enabled: false,
        expiresAt: null,
        sos: false,
        updatedAt: serverTimestamp()
      });
      showMessage(`Sharing with ${contact.profile?.displayName || "your contact"} is off.`);
    } catch (error) {
      showMessage(friendlyError(error));
    }
  }

  async function togglePause() {
    if (!user || !profile) return;
    const batch = writeBatch(db);
    const userRef = doc(db, "users", user.uid);
    const locationRef = doc(db, "locations", user.uid);
    if (profile.sharingPaused) {
      batch.update(userRef, { sharingPaused: false, updatedAt: serverTimestamp() });
    } else {
      batch.update(userRef, { sharingPaused: true, updatedAt: serverTimestamp() });
      batch.delete(locationRef);
    }
    try {
      await batch.commit();
      showMessage(profile.sharingPaused ? "Location sharing resumed for your selected people." : "All location sharing is paused. Your stored location was cleared.");
    } catch (error) {
      showMessage(friendlyError(error));
    }
  }

  async function sendInvite() {
    if (!user) return;
    setBusy(true);
    try {
      const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
      const randomBytes = new Uint8Array(8);
      crypto.getRandomValues(randomBytes);
      const code = Array.from(randomBytes, (byte) => alphabet[byte % alphabet.length]).join("");
      const inviteRef = doc(db, "invites", code);
      const expiresAt = Timestamp.fromDate(new Date(Date.now() + 24 * 60 * 60_000));
      await runTransaction(db, async (transaction) => {
        const current = await transaction.get(inviteRef);
        if (current.exists()) throw new Error("A rare code collision occurred. Please create another invite.");
        transaction.set(inviteRef, {
          code,
          fromUid: user.uid,
          createdAt: serverTimestamp(),
          expiresAt,
          used: false
        });
      });
      setCreatedInvite(code);
      showMessage("Invite created. It can be used once and expires in 24 hours.");
    } catch (error) {
      showMessage(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  async function shareInvite() {
    try {
      const baseUrl = Capacitor.isNativePlatform()
        ? import.meta.env.VITE_PUBLIC_APP_URL || `https://${import.meta.env.VITE_FIREBASE_PROJECT_ID}.web.app`
        : location.origin;
      const url = new URL("/", baseUrl);
      url.searchParams.set("join", createdInvite);
      if (navigator.share) {
        await navigator.share({ title: "Join my HereI'am circle", text: `Use invite code ${createdInvite} to connect with me.`, url: url.toString() });
      } else if (navigator.clipboard) {
        await navigator.clipboard.writeText(url.toString());
        showMessage("Invite link copied. Only share it with the person you intend to connect.");
      } else {
        showMessage(`Invite code: ${createdInvite}`);
      }
    } catch (error) {
      if (error instanceof Error && error.name === "AbortError") return;
      showMessage(friendlyError(error));
    }
  }

  async function joinCircle() {
    if (!user) return;
    const code = joinCode.trim().toUpperCase();
    if (!/^[A-HJ-NP-Z2-9]{8}$/.test(code)) {
      showMessage("Enter the 8-character invite code.");
      return;
    }
    setBusy(true);
    try {
      const inviteRef = doc(db, "invites", code);
      await runTransaction(db, async (transaction) => {
        const inviteSnapshot = await transaction.get(inviteRef);
        if (!inviteSnapshot.exists()) throw new Error("That invite code doesn't exist or has expired.");
        const invite = inviteSnapshot.data();
        if (invite.used) throw new Error("That invite has already been used.");
        if (invite.expiresAt.toMillis() <= Date.now()) throw new Error("That invite has expired.");
        if (invite.fromUid === user.uid) throw new Error("You can't join your own invite.");
        const id = connectionId(user.uid, invite.fromUid as string);
        const connectionRef = doc(db, "connections", id);
        const firstBlock = doc(db, "blocks", blockId(user.uid, invite.fromUid as string));
        const secondBlock = doc(db, "blocks", blockId(invite.fromUid as string, user.uid));
        const [connectionSnapshot, blockSnapshot, reverseBlockSnapshot] = await Promise.all([
          transaction.get(connectionRef),
          transaction.get(firstBlock),
          transaction.get(secondBlock)
        ]);
        if (connectionSnapshot.exists()) throw new Error("You're already connected.");
        if (blockSnapshot.exists() || reverseBlockSnapshot.exists()) throw new Error("This invite can't be accepted.");
        transaction.set(connectionRef, {
          userIds: [user.uid, invite.fromUid as string].sort(),
          inviteCode: code,
          createdAt: serverTimestamp()
        });
        transaction.update(inviteRef, {
          used: true,
          usedBy: user.uid,
          usedAt: serverTimestamp()
        });
      });
      setJoinCode("");
      setCreatedInvite("");
      history.replaceState(null, "", location.pathname);
      showMessage("You're connected. Both of you choose separately whether to share location.");
      setScreen("contacts");
    } catch (error) {
      showMessage(friendlyError(error));
    } finally {
      setBusy(false);
    }
  }

  async function removeContact(contact: CircleContact, shouldBlock = false) {
    if (!user) return;
    const name = contact.profile?.displayName || "this person";
    if (!window.confirm(`${shouldBlock ? "Block" : "Remove"} ${name}? This will stop location sharing in both directions.`)) return;
    const batch = writeBatch(db);
    batch.delete(doc(db, "connections", connectionId(user.uid, contact.uid)));
    batch.delete(doc(db, "sharing", sharingId(user.uid, contact.uid)));
    batch.delete(doc(db, "sharing", sharingId(contact.uid, user.uid)));
    batch.delete(doc(db, "pings", sharingId(user.uid, contact.uid)));
    batch.delete(doc(db, "pings", sharingId(contact.uid, user.uid)));
    if (shouldBlock) {
      batch.set(doc(db, "blocks", blockId(user.uid, contact.uid)), {
        blockerUid: user.uid,
        blockedUid: contact.uid,
        createdAt: serverTimestamp()
      });
    }
    try {
      await batch.commit();
      if (selectedUid === contact.uid) setSelectedUid(null);
      showMessage(shouldBlock ? `${name} is blocked and disconnected.` : `${name} was removed from your circle.`);
    } catch (error) {
      showMessage(friendlyError(error));
    }
  }

  async function savePlace(event: FormEvent) {
    event.preventDefault();
    const lat = Number(newPlace.lat);
    const lng = Number(newPlace.lng);
    if (!newPlace.name.trim() || !Number.isFinite(lat) || Math.abs(lat) > 90 || !Number.isFinite(lng) || Math.abs(lng) > 180) {
      showMessage("Enter a place name and valid latitude/longitude coordinates.");
      return;
    }
    setPlaces((previous) => [...previous, {
      id: crypto.randomUUID(),
      name: newPlace.name.trim(),
      lat,
      lng,
      radius: 100
    }]);
    setNewPlace({ name: "", lat: "", lng: "" });
    showMessage("Place saved on this device only.");
  }

  async function enableArrivalAlerts() {
    if (arrivalAlerts) {
      setArrivalAlerts(false);
      return;
    }
    if (!("Notification" in window)) {
      showMessage("This browser doesn't support notifications. In-app arrival alerts are still available.");
      setArrivalAlerts(true);
      return;
    }
    if (Notification.permission === "default") {
      try {
        const permission = await Notification.requestPermission();
        setArrivalAlerts(permission === "granted");
        if (permission !== "granted") showMessage("Notifications weren't enabled. Arrival alerts will stay off.");
      } catch (error) {
        showMessage(`Couldn't request notification permission. ${friendlyError(error)}`);
      }
      return;
    }
    setArrivalAlerts(Notification.permission === "granted");
  }

  async function requestPing(contact: CircleContact) {
    setPendingIntent({ kind: "ping", contactUid: contact.uid });
  }

  function fitAll() {
    setSelectedUid(null);
    setFitVersion((version) => version + 1);
  }

  function locateMe() {
    setSelectedUid(null);
    if (!profile?.sharingPaused && activeOutgoing.length > 0 && myPosition) {
      setLocateVersion((version) => version + 1);
      return;
    }
    setPendingIntent({ kind: "locate" });
  }

  async function installApp() {
    if (!installPrompt) {
      showMessage("Use your browser menu and choose “Add to Home Screen” or “Install app”.");
      return;
    }
    await installPrompt.prompt();
    await installPrompt.userChoice;
    setInstallPrompt(null);
  }

  function deleteAccount() {
    setDeleteDialogOpen(true);
  }

  async function confirmDeleteAccount() {
    if (!user || !profile) return;
    const passwordProvider = user.providerData.find((provider) => provider.providerId === "password");
    if (passwordProvider && !deletePassword) {
      showMessage("Enter your password to confirm account deletion.");
      return;
    }
    setBusy(true);
    try {
      if (passwordProvider) {
        await reauthenticateWithCredential(user, EmailAuthProvider.credential(user.email || "", deletePassword));
      } else if (Capacitor.isNativePlatform()) {
        await reauthenticateWithCredential(user, await getNativeGoogleCredential());
      } else {
        await reauthenticateWithPopup(user, new GoogleAuthProvider());
      }

      const connectionSnapshot = await getDocs(query(collection(db, "connections"), where("userIds", "array-contains", user.uid)));
      for (const connection of connectionSnapshot.docs) {
        const otherUid = (connection.data().userIds as string[]).find((uid) => uid !== user.uid);
        if (!otherUid) continue;
        const batch = writeBatch(db);
        batch.delete(connection.ref);
        batch.delete(doc(db, "sharing", sharingId(user.uid, otherUid)));
        batch.delete(doc(db, "sharing", sharingId(otherUid, user.uid)));
        batch.delete(doc(db, "pings", sharingId(user.uid, otherUid)));
        batch.delete(doc(db, "pings", sharingId(otherUid, user.uid)));
        await batch.commit();
      }

      const ownedQueries = await Promise.all([
        getDocs(query(collection(db, "invites"), where("fromUid", "==", user.uid))),
        getDocs(query(collection(db, "sharing"), where("ownerUid", "==", user.uid))),
        getDocs(query(collection(db, "blocks"), where("blockerUid", "==", user.uid)))
      ]);
      const ownedDocs = ownedQueries.flatMap((snapshot) => snapshot.docs);
      for (let offset = 0; offset < ownedDocs.length; offset += 400) {
        const batch = writeBatch(db);
        ownedDocs.slice(offset, offset + 400).forEach((item) => batch.delete(item.ref));
        await batch.commit();
      }

      const finalBatch = writeBatch(db);
      finalBatch.delete(doc(db, "locations", user.uid));
      finalBatch.delete(doc(db, "usernames", profile.username));
      finalBatch.delete(doc(db, "users", user.uid));
      await finalBatch.commit();
      await deleteUser(user);
      setDeleteDialogOpen(false);
      setDeletePassword("");
      showMessage("Your account and personal location data were deleted.");
    } catch (error) {
      setDeletePassword("");
      showMessage(`Account deletion did not finish. ${friendlyError(error)}`);
    } finally {
      setBusy(false);
    }
  }

  async function saveDisplayName(event: FormEvent) {
    event.preventDefault();
    if (!user || !displayNameEdit?.trim()) return;
    try {
      await updateDoc(doc(db, "users", user.uid), { displayName: displayNameEdit.trim() });
      setDisplayNameEdit(null);
      showMessage("Display name updated.");
    } catch (error) {
      showMessage(friendlyError(error));
    }
  }

  async function signOutUser() {
    try {
      await signOut(auth);
      setScreen("map");
      setContacts([]);
      setSelectedUid(null);
      setDetailUid(null);
    } catch (error) {
      showMessage(friendlyError(error));
    }
  }

  function selectContact(uid: string) {
    setSelectedUid(uid);
    setDetailUid(null);
    setScreen("map");
  }

  function openContactDetail(uid: string) {
    setDetailUid(uid);
  }

  if (!isFirebaseConfigured) return <SetupRequired />;
  if (authLoading) return <div className="app-loading"><span className="loading-spinner" /> Loading your private space…</div>;
  if (!user) {
    return (
      <AuthPage
        mode={authMode}
        setMode={(mode) => { setAuthMode(mode); setFormError(""); }}
        onLogin={handleLogin}
        onSignup={handleSignup}
        onGoogle={handleGoogle}
        busy={busy}
        error={formError}
      />
    );
  }
  if (profileLoading) return <div className="app-loading"><span className="loading-spinner" /> Loading your circle…</div>;
  if (!profile) {
    return <ProfileSetup user={user} onSave={handleProfileSave} busy={busy} error={formError} />;
  }

  const filteredContacts = contacts.filter((contact) =>
    (contact.profile?.displayName || "").toLowerCase().includes(search.trim().toLowerCase())
  );
  const effectiveSharingCount = profile.sharingPaused ? 0 : activeOutgoing.length;
  const detailContact = detailUid ? contacts.find((contact) => contact.uid === detailUid) || null : null;

  function toggleShareDurationForNextContact(value: DurationOption) {
    setShareDuration(value);
  }

  function handleSheetPointerUp(event: PointerEvent<HTMLDivElement>) {
    if (dragStart.current === null) return;
    const delta = event.clientY - dragStart.current;
    if (delta < -35) {
      ignoreNextSheetClick.current = true;
      setSheetExpanded(true);
    }
    if (delta > 35) {
      ignoreNextSheetClick.current = true;
      setSheetExpanded(false);
    }
    dragStart.current = null;
  }

  function handleSheetClick() {
    if (ignoreNextSheetClick.current) {
      ignoreNextSheetClick.current = false;
      return;
    }
    setSheetExpanded((expanded) => !expanded);
  }

  const renderBottomNav = (extraClass = "") => (
    <nav className={`bottom-nav ${extraClass}`} aria-label="App navigation">
      <button
        type="button"
        className={`bottom-nav-btn ${screen === "map" ? "nav-active" : ""}`}
        onClick={() => setScreen("map")}
      >
        <Home size={20} />
        <span>Home</span>
      </button>
      <button
        type="button"
        className={`bottom-nav-btn ${screen === "invite" ? "nav-active" : ""}`}
        onClick={() => setScreen("invite")}
      >
        <UserPlus size={20} />
        <span>Invite</span>
      </button>
      <div className="bottom-nav-center-wrap">
        <button
          type="button"
          className="bottom-nav-center-pin"
          aria-label={screen === "map" ? "Center on my location" : "Open live map"}
          title={screen === "map" ? "Center on my location" : "Open live map"}
          onClick={() => {
            if (screen === "map") locateMe();
            else setScreen("map");
          }}
        >
          <MapPin size={23} fill="currentColor" />
        </button>
      </div>
      <button
        type="button"
        className={`bottom-nav-btn ${screen === "contacts" ? "nav-active" : ""}`}
        onClick={() => setScreen("contacts")}
      >
        <Users size={20} />
        <span>Friends</span>
      </button>
      <button
        type="button"
        className={`bottom-nav-btn ${screen === "settings" || screen === "privacy" ? "nav-active" : ""}`}
        onClick={() => setScreen("settings")}
      >
        <UserIcon size={20} />
        <span>Profile</span>
      </button>
    </nav>
  );

  return (
    <main className={`app-frame ${darkMode ? "dark-theme" : ""}`}>
      {!online && !isOfflineBannerDismissed && (
        <div className="offline-banner" role="status">
          <AlertTriangle size={15} /> Offline. Live location updates may be delayed.
          <button onClick={() => setIsOfflineBannerDismissed(true)} aria-label="Dismiss offline message"><X size={15} /></button>
        </div>
      )}

      {detailContact ? (
        <ContactDetailScreen
          contact={detailContact}
          myPosition={myPosition}
          now={now}
          duration={shareDuration}
          onDuration={toggleShareDurationForNextContact}
          onBack={() => setDetailUid(null)}
          onShare={(enabled) => void toggleShare(detailContact, enabled)}
          onPing={() => void requestPing(detailContact)}
          onViewOnMap={() => selectContact(detailContact.uid)}
          onRemove={() => { void removeContact(detailContact); setDetailUid(null); }}
          onBlock={() => { void removeContact(detailContact, true); setDetailUid(null); }}
        />
      ) : screen === "map" ? (
        <section className="map-screen">
          {/* Screen 3 Top Blue Header + Docked Search */}
          <div className="map-top-chrome">
            <header className="map-header">
              <button
                type="button"
                className="header-icon"
                aria-label="Open friends list"
                onClick={() => setScreen("contacts")}
              >
                <Menu size={21} />
              </button>
              <div className="header-brand-center">
                <BrandWordmark light />
              </div>
              <button
                type="button"
                className={`header-icon ${arrivalAlerts ? "header-icon-active" : ""}`}
                aria-label="Arrival alerts & settings"
                onClick={() => setScreen("settings")}
              >
                <Bell size={20} />
              </button>
            </header>

            <div className="map-search-wrap">
              <label className="map-search">
                <Search size={18} />
                <input
                  aria-label="Search people"
                  placeholder="Search people..."
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                />
                {search && (
                  <button type="button" aria-label="Clear search" onClick={() => setSearch("")}>
                    <X size={16} />
                  </button>
                )}
              </label>

              {effectiveSharingCount > 0 && (
                <div className="share-status-strip">
                  <span className="live-pulse" />
                  Sharing live with {effectiveSharingCount} {effectiveSharingCount === 1 ? "person" : "people"}
                </div>
              )}
            </div>
          </div>

          <div className="map-actions">
            <button className="map-round-fab" onClick={locateMe} aria-label="Go to my location" title="Go to my location">
              <LocateFixed size={21} />
            </button>
            <button className="map-round-fab" onClick={() => void fitAll()} aria-label="Fit everyone on map" title="Fit everyone on map">
              <Layers size={20} />
            </button>
            {contacts.length > 0 && (
              <button className="sos-round-fab" onClick={() => setPendingIntent({ kind: "sos" })} title="Share SOS for one hour">
                <Siren size={17} /><span>SOS</span>
              </button>
            )}
          </div>

          <LiveMap
            contacts={search ? filteredContacts : contacts}
            myPosition={effectiveSharingCount > 0 ? myPosition : localPosition}
            myPositionIsShared={effectiveSharingCount > 0}
            selectedUid={selectedUid}
            now={now}
            fitVersion={fitVersion}
            locateVersion={locateVersion}
            onSelect={openContactDetail}
          />

          <section
            className={`contact-sheet ${sheetExpanded ? "sheet-expanded" : ""}`}
            aria-label="My Loved Ones"
          >
            <div
              className="sheet-handle-area"
              onClick={handleSheetClick}
              onPointerDown={(event) => { dragStart.current = event.clientY; }}
              onPointerUp={handleSheetPointerUp}
              onPointerCancel={() => { dragStart.current = null; }}
            >
              <span className="sheet-handle" />
              <div className="sheet-title-row">
                <div>
                  <h2>My Loved Ones</h2>
                  <p className="sheet-subtitle">
                    {contacts.length ? `${contacts.length} in your trusted circle` : "Invite someone you trust to get started"}
                  </p>
                </div>
                <button className="see-all" onClick={(event) => { event.stopPropagation(); setScreen("contacts"); }}>
                  See All <ArrowRight size={14} />
                </button>
              </div>
            </div>

            {connectionsLoading ? (
              <div className="empty-contacts"><span className="loading-spinner loading-spinner-small" /> Loading your circle…</div>
            ) : contacts.length === 0 ? (
              <div className="empty-contacts">
                <Users size={20} />
                <span>No one in your circle yet.</span>
                <button onClick={() => setScreen("invite")}>Invite someone</button>
              </div>
            ) : sheetExpanded || search ? (
              <div className="contact-list loved-ones-rows">
                {filteredContacts.map((contact) => (
                  <ContactRow
                    key={contact.uid}
                    contact={contact}
                    myPosition={myPosition}
                    now={now}
                    onSelect={() => openContactDetail(contact.uid)}
                    onShare={(enabled) => void toggleShare(contact, enabled)}
                  />
                ))}
                {filteredContacts.length === 0 && <p className="empty-search">No contacts match &ldquo;{search}&rdquo;.</p>}
              </div>
            ) : (
              <div className="contact-list loved-ones-strip">
                {filteredContacts.map((contact) => {
                  const incoming = isShareActive(contact.sharingWithMe, now);
                  const latest = contact.location?.updatedAt || null;
                  const isLive = incoming && contact.location && now - timestampFrom(latest) < 30_000;
                  const shortName = (contact.profile?.displayName || "Friend").trim().split(/\s+/)[0];
                  const statusText = incoming
                    ? contact.location
                      ? isLive ? "Online" : formatLastSeen(latest).replace("Last seen ", "")
                      : "Waiting"
                    : contact.ping && contact.ping.expiresAt.toMillis() > now
                      ? "Check-in"
                      : "Offline";

                  return (
                    <button
                      type="button"
                      key={contact.uid}
                      className="loved-one-tile"
                      onClick={() => openContactDetail(contact.uid)}
                    >
                      <span className="avatar-wrap">
                        <Avatar profile={contact.profile} />
                        <span className={`presence-dot ${isLive ? "presence-live" : ""}`} />
                      </span>
                      <strong>{shortName}</strong>
                      <small className={isLive ? "status-online" : ""}>{statusText}</small>
                    </button>
                  );
                })}
              </div>
            )}

            {renderBottomNav()}
          </section>
        </section>
      ) : (
        <section className="content-screen">
          <header className="content-header">
            <button className="back-button" aria-label="Back to map" onClick={() => setScreen("map")}><ArrowLeft size={20} /></button>
            <div>
              <p className="eyebrow">HereI&apos;am</p>
              <h1>{screen === "contacts" ? "Your circle" : screen === "invite" ? "Connect with someone" : screen === "privacy" ? "Privacy, your way" : "Your settings"}</h1>
            </div>
            {effectiveSharingCount > 0 && <span className="content-sharing-badge"><span className="live-pulse" /> Sharing with {effectiveSharingCount}</span>}
            <button className="theme-toggle" aria-label={darkMode ? "Switch to light mode" : "Switch to dark mode"} onClick={() => setDarkMode((value) => !value)}>
              {darkMode ? <Sun size={18} /> : <Moon size={18} />}
            </button>
          </header>
          <div className="content-scroll">
            {screen === "contacts" && (
              <>
                <div className="content-intro"><p>Connections are mutual. Location sharing is separate, always off by default, and controlled person by person.</p><button className="button button-primary" onClick={() => setScreen("invite")}><Plus size={17} /> Invite someone</button></div>
                {connectionsLoading
                  ? <div className="empty-state"><span className="loading-spinner" /><h2>Loading your circle…</h2></div>
                  : contacts.length === 0
                  ? <EmptyState icon={<Users size={25} />} title="Your circle starts with trust" message="Connect with a loved one using a private, one-use invite code." action="Create an invite" onAction={() => setScreen("invite")} />
                  : <div className="contacts-page-list">{contacts.map((contact) => (
                    <ContactCard
                      key={contact.uid}
                      contact={contact}
                      now={now}
                      duration={shareDuration}
                      onDuration={toggleShareDurationForNextContact}
                      onShare={(enabled) => void toggleShare(contact, enabled)}
                      onPing={() => void requestPing(contact)}
                      onOpenDetail={() => openContactDetail(contact.uid)}
                      onSelect={() => selectContact(contact.uid)}
                      onRemove={() => void removeContact(contact)}
                      onBlock={() => void removeContact(contact, true)}
                    />
                  ))}</div>}
              </>
            )}

            {screen === "invite" && (
              <div className="invite-layout">
                <article className="invite-card">
                  <div className="invite-icon"><Plus size={23} /></div>
                  <p className="eyebrow">Your Invite</p>
                  <h2>Invite someone you trust.</h2>
                  <p>Create a private 8-character code. It can be used once and expires after 24 hours.</p>
                  {createdInvite
                    ? <div className="invite-code-row"><code>{createdInvite}</code><button className="button button-secondary" onClick={() => void shareInvite()}>Share invite <ArrowRight size={15} /></button></div>
                    : <button className="button button-primary full-button" disabled={busy} onClick={() => void sendInvite()}>{busy ? "Creating…" : "Create invite code"} <ArrowRight size={16} /></button>}
                  <div className="privacy-inline"><Shield size={16} /><span>Connecting doesn&apos;t share anyone&apos;s location. Each person chooses separately.</span></div>
                </article>
                <article className="join-card">
                  <div className="invite-icon pale"><KeyRound size={22} /></div>
                  <p className="eyebrow">Have a Code?</p>
                  <h2>Join a circle.</h2>
                  <p>Enter the code someone shared with you. You&apos;ll both appear in each other&apos;s contacts.</p>
                  <form onSubmit={(event) => { event.preventDefault(); void joinCircle(); }}>
                    <label className="sr-label" htmlFor="join-code">8-character invite code</label>
                    <input id="join-code" autoCapitalize="characters" maxLength={8} placeholder="ABCD2345" value={joinCode} onChange={(event) => setJoinCode(event.target.value.toUpperCase())} />
                    <button className="button button-primary full-button" disabled={busy || joinCode.length !== 8}>Connect securely <ArrowRight size={16} /></button>
                  </form>
                  <p className="small-note">Codes expire after 24 hours and work once.</p>
                </article>
              </div>
            )}

            {screen === "settings" && (
              <div className="settings-layout">
                <section className="settings-profile">
                  <Avatar profile={profile} size="large" />
                  <div><h2>{profile.displayName}</h2><p>@{profile.username}</p></div>
                  <button className="button button-secondary compact" onClick={() => setDisplayNameEdit(profile.displayName)}>Edit name</button>
                </section>
                {displayNameEdit !== null && (
                  <form className="edit-name-form" onSubmit={(event) => { void saveDisplayName(event); }}>
                    <label>Display name<input required maxLength={60} value={displayNameEdit} onChange={(event) => setDisplayNameEdit(event.target.value)} /></label>
                    <button className="button button-primary" type="submit">Save</button>
                    <button type="button" className="button button-secondary" onClick={() => setDisplayNameEdit(null)}>Cancel</button>
                  </form>
                )}
                <section className="settings-card">
                  <div className="settings-heading"><span className="settings-icon"><Shield size={18} /></span><div><h2>Location sharing</h2><p>Only people you select can see your latest location.</p></div></div>
                  <div className="setting-row"><div><strong>Pause all sharing</strong><small>{profile.sharingPaused ? "Your location is hidden from everyone." : `${activeOutgoing.length} selected ${activeOutgoing.length === 1 ? "person" : "people"} can see your location.`}</small></div><Switch checked={profile.sharingPaused} onChange={() => void togglePause()} label="Pause all location sharing" /></div>
                  <div className="setting-row"><div><strong>Share duration</strong><small>Used the next time you turn on sharing.</small></div>
                    <select aria-label="Default location share duration" value={shareDuration} onChange={(event) => setShareDuration(event.target.value as DurationOption)}>
                      <option value="until-off">Until I turn it off</option><option value="1-hour">1 hour</option><option value="8-hours">8 hours</option>
                    </select>
                  </div>
                  <button className="setting-link" onClick={() => setScreen("privacy")}><Shield size={16} /> Read the privacy explanation <ArrowRight size={15} /></button>
                </section>
                <section className="settings-card">
                  <div className="settings-heading"><span className="settings-icon"><Bell size={18} /></span><div><h2>Arrival alerts</h2><p>Get an alert when a sharing contact reaches a saved place.</p></div></div>
                  <div className="setting-row"><div><strong>Arrival notifications</strong><small>Places and geofence checks stay on this device.</small></div><Switch checked={arrivalAlerts} onChange={() => void enableArrivalAlerts()} label="Enable arrival alerts" /></div>
                  <form className="place-form" onSubmit={(event) => void savePlace(event)}>
                    <label>Place name<input required maxLength={40} placeholder="Home, school…" value={newPlace.name} onChange={(event) => setNewPlace((value) => ({ ...value, name: event.target.value }))} /></label>
                    <label>Latitude<input required inputMode="decimal" placeholder="23.78" value={newPlace.lat} onChange={(event) => setNewPlace((value) => ({ ...value, lat: event.target.value }))} /></label>
                    <label>Longitude<input required inputMode="decimal" placeholder="90.41" value={newPlace.lng} onChange={(event) => setNewPlace((value) => ({ ...value, lng: event.target.value }))} /></label>
                    <button className="button button-secondary"><Plus size={16} /> Save place</button>
                  </form>
                  {places.map((place) => <div className="saved-place" key={place.id}><MapPin size={15} /><span>{place.name}</span><small>{place.radius} m radius · stored on this device</small><button aria-label={`Remove ${place.name}`} onClick={() => setPlaces((all) => all.filter((item) => item.id !== place.id))}><X size={15} /></button></div>)}
                </section>
                <section className="settings-card">
                  <div className="settings-heading"><span className="settings-icon"><Settings size={18} /></span><div><h2>App preferences</h2><p>Make HereI&apos;am feel comfortable on this device.</p></div></div>
                  <div className="setting-row"><div><strong>Dark mode</strong><small>Theme applies only to this device.</small></div><Switch checked={darkMode} onChange={() => setDarkMode((value) => !value)} label="Enable dark mode" /></div>
                  <div className="setting-row"><div><strong>Install app</strong><small>Add HereI&apos;am to your home screen.</small></div><button className="button button-secondary compact" onClick={() => void installApp()}>Install</button></div>
                  <button className="setting-link" onClick={() => setScreen("privacy")}><Shield size={16} /> Privacy policy <ArrowRight size={15} /></button>
                </section>
                <section className="settings-card settings-danger">
                  <div className="settings-heading"><span className="settings-icon danger"><AlertTriangle size={18} /></span><div><h2>Account</h2><p>Sign out or permanently remove your data.</p></div></div>
                  <div className="account-actions"><button className="button button-secondary" onClick={() => void signOutUser()}><LogOut size={16} /> Log out</button><button className="button button-danger" onClick={() => void deleteAccount()}>Delete my account</button></div>
                </section>
              </div>
            )}

            {screen === "privacy" && (
              <article className="privacy-page">
                <div className="privacy-hero"><Shield size={26} /><p className="eyebrow">Your Location Is Yours</p><h2>Close, because you choose to be.</h2><p>HereI&apos;am is designed around clear consent, not background surveillance.</p></div>
                <section><h3>How sharing works</h3><ul><li>Connecting with someone does <strong>not</strong> share location.</li><li>You turn on sharing separately for each contact. It starts off for everyone.</li><li>You can choose a duration, pause all sharing, or stop for one person at any time.</li><li>When sharing stops or expires, the latest location is deleted from Firestore.</li><li>Live location is collected only while the app is open and active sharing is on. The map&apos;s one-time locate action stays in this page and is not uploaded or shared. There is no location history.</li></ul></section>
                <section><h3>What is stored</h3><ul><li>Your profile and connections are stored in Firebase to provide sign-in and your circle.</li><li>One latest location document is stored only while you are actively sharing.</li><li>Invite codes are single-use and expire after 24 hours. One-time “I&apos;m here” pings expire after 5 minutes.</li><li>Saved places and theme preferences stay in your browser&apos;s local storage.</li></ul></section>
                <section><h3>Third-party services</h3><ul><li>Firebase Authentication and Cloud Firestore process account, connection, and consent data.</li><li>OpenStreetMap tile servers receive map tile requests from your device; map tiles may reveal the viewed area and your IP address to those servers.</li><li>Location links are sent only when you choose the share action in your device or browser.</li></ul></section>
                <section><h3>Your controls</h3><p>Remove or block a contact to end the connection and both directions of location sharing. Delete your account to remove your profile, connections, invites, sharing settings, and latest location. Account deletion needs a recent sign-in.</p></section>
                <p className="privacy-disclaimer">This short in-app explanation describes this app&apos;s behavior and is not legal advice. Firebase project owners must secure and configure their own project before inviting anyone.</p>
              </article>
            )}
          </div>
          {renderBottomNav("content-bottom-nav")}
        </section>
      )}

      {pendingIntent && (
        <div className="modal-backdrop" role="presentation">
          <section className="consent-modal" role="dialog" aria-modal="true" aria-labelledby="consent-title">
            <button className="modal-close" aria-label="Close" onClick={() => setPendingIntent(null)}><X size={19} /></button>
            {pendingIntent.kind === "sos"
              ? <div className="consent-icon sos"><Siren size={24} /></div>
              : <div className="consent-icon"><LocateFixed size={23} /></div>}
            <p className="eyebrow">{pendingIntent.kind === "sos" ? "SOS · One Hour" : pendingIntent.kind === "locate" ? "On This Device Only" : "Location Permission"}</p>
            <h2 id="consent-title">
              {pendingIntent.kind === "share" ? `Share with ${contacts.find((contact) => contact.uid === pendingIntent.contactUid)?.profile?.displayName || "this person"}?`
                : pendingIntent.kind === "ping" ? "Send a one-time location?"
                  : pendingIntent.kind === "locate" ? "Show your location on this map?"
                    : "Share your location with your circle?"}
            </h2>
            <p>
              {pendingIntent.kind === "share"
                ? `Only this person will see your live location${shareDuration === "until-off" ? " until you turn it off" : ` for ${shareDuration === "1-hour" ? "one" : "eight"} hour${shareDuration === "1-hour" ? "" : "s"}`}. Your location is requested only after you continue.`
                : pendingIntent.kind === "ping"
                  ? "Your current location will be sent only to this contact as a one-time check-in. The ping expires in 5 minutes."
                  : pendingIntent.kind === "locate"
                    ? "Your current location will be used to center the map and will stay on this device. It will not be uploaded or shared."
                    : "This sends your live location to every person in your circle for one hour. SOS will be highlighted for them. Continue only if it is safe to do so."}
            </p>
            <div className="permission-note"><LockKeyhole size={16} /><span>{pendingIntent.kind === "locate" ? "Browser location permission is requested only after you continue. This does not turn on sharing." : "Browser location permission is requested after you tap Continue. You can still stop sharing at any time."}</span></div>
            <div className="modal-actions"><button className="button button-secondary" onClick={() => setPendingIntent(null)}>Not now</button><button className={`button ${pendingIntent.kind === "sos" ? "button-sos" : "button-primary"}`} disabled={busy} onClick={() => void continueLocationConsent()}>{busy ? "Waiting…" : pendingIntent.kind === "ping" ? "Send I'm here" : pendingIntent.kind === "sos" ? "Confirm SOS" : pendingIntent.kind === "locate" ? "Show my location" : "Continue & allow location"} <ArrowRight size={16} /></button></div>
          </section>
        </div>
      )}

      {deleteDialogOpen && (
        <div className="modal-backdrop" role="presentation">
          <section className="consent-modal delete-modal" role="dialog" aria-modal="true" aria-labelledby="delete-title">
            <button className="modal-close" aria-label="Close" onClick={() => { setDeleteDialogOpen(false); setDeletePassword(""); }}><X size={19} /></button>
            <div className="consent-icon sos"><AlertTriangle size={23} /></div>
            <p className="eyebrow">Permanent Action</p>
            <h2 id="delete-title">Delete your account?</h2>
            <p>This permanently removes your profile, connections, invites, sharing settings, and latest location. Recent sign-in is required. This cannot be undone.</p>
            {user.providerData.some((provider) => provider.providerId === "password") && (
              <label className="delete-password">Confirm with your password<input type="password" autoComplete="current-password" value={deletePassword} onChange={(event) => setDeletePassword(event.target.value)} /></label>
            )}
            <div className="modal-actions"><button className="button button-secondary" disabled={busy} onClick={() => { setDeleteDialogOpen(false); setDeletePassword(""); }}>Cancel</button><button className="button button-danger" disabled={busy} onClick={() => void confirmDeleteAccount()}>{busy ? "Deleting…" : "Delete permanently"} <X size={15} /></button></div>
          </section>
        </div>
      )}

      {toast && <div className="toast-message" role="status" aria-live="polite"><Check size={16} />{toast}<button aria-label="Dismiss message" onClick={() => setToast("")}><X size={14} /></button></div>}
    </main>
  );
}

function ContactDetailScreen({ contact, myPosition, now, duration, onDuration, onBack, onShare, onPing, onViewOnMap, onRemove, onBlock }: {
  contact: CircleContact;
  myPosition: LiveLocation | null;
  now: number;
  duration: DurationOption;
  onDuration: (duration: DurationOption) => void;
  onBack: () => void;
  onShare: (enabled: boolean) => void;
  onPing: () => void;
  onViewOnMap: () => void;
  onRemove: () => void;
  onBlock: () => void;
}) {
  const [menuOpen, setMenuOpen] = useState(false);
  const sharingMine = isShareActive(contact.sharingWithThem, now);
  const sharingMe = isShareActive(contact.sharingWithMe, now);
  const latest = contact.location?.updatedAt || null;
  const isLive = sharingMe && Boolean(contact.location) && now - timestampFrom(latest) < 30_000;
  const hasPing = Boolean(contact.ping && contact.ping.expiresAt.toMillis() > now);
  const distance = sharingMe && myPosition && contact.location
    ? formatDistance(distanceMeters(myPosition, contact.location))
    : null;
  const statusSummary = sharingMe
    ? contact.location
      ? `${isLive ? "Online" : formatLastSeen(latest)}${distance ? ` · ${distance}` : ""}`
      : "Sharing · waiting for location"
    : hasPing
      ? "Sent a one-time check-in"
      : "Offline · location not shared";

  const locationPrimary = sharingMe && contact.location
    ? distance || `${contact.location.lat.toFixed(4)}, ${contact.location.lng.toFixed(4)}`
    : hasPing && contact.ping
      ? `${contact.ping.lat.toFixed(4)}, ${contact.ping.lng.toFixed(4)} (Check-in)`
      : "Location unavailable";

  const locationSecondary = sharingMe && contact.location
    ? `Accurate up to ~${Math.round(contact.location.accuracy)} meters`
    : "Only visible when they turn on sharing";

  return (
    <section className="detail-screen">
      <div className="detail-hero-bg">
        <div className="detail-top-bar">
          <button type="button" className="detail-icon-btn" aria-label="Back to map" onClick={onBack}>
            <ArrowLeft size={21} />
          </button>
          <div style={{ position: "relative" }}>
            <button
              type="button"
              className="detail-icon-btn"
              aria-label={`More options for ${contact.profile?.displayName || "contact"}`}
              onClick={() => setMenuOpen((open) => !open)}
            >
              <MoreVertical size={20} />
            </button>
            {menuOpen && (
              <div className="contact-menu">
                <button onClick={() => { setMenuOpen(false); onRemove(); }}>Remove contact</button>
                <button className="danger-text" onClick={() => { setMenuOpen(false); onBlock(); }}>Block contact</button>
              </div>
            )}
          </div>
        </div>
      </div>

      <div className="detail-body">
        <div className="detail-identity">
          <span className="avatar-wrap">
            <Avatar profile={contact.profile} size="hero" />
            <span className={`presence-dot presence-dot-lg ${isLive ? "presence-live" : ""}`} />
          </span>
          <h1>{contact.profile?.displayName || "Friend"}</h1>
          <div className="detail-status-line">
            <span className={`detail-status-dot ${isLive ? "online" : ""}`} />
            <span>{statusSummary}</span>
          </div>
        </div>

        <div className="detail-info-list">
          <div className="detail-row">
            <span className="detail-row-icon"><MapPin size={19} /></span>
            <div className="detail-row-text">
              <strong>{locationPrimary}</strong>
              <small>{locationSecondary}</small>
            </div>
          </div>

          <div className="detail-row detail-row-highlight">
            <span className="detail-row-icon"><Navigation size={19} /></span>
            <div className="detail-row-text">
              <strong>Location Sharing</strong>
              <small>
                {sharingMine
                  ? `Sharing your location with ${contact.profile?.displayName || "this person"}`
                  : "Off · Only they can see your live location"}
              </small>
            </div>
            <Switch
              checked={sharingMine}
              onChange={() => onShare(!sharingMine)}
              label={`Share your location with ${contact.profile?.displayName || "this person"}`}
            />
          </div>

          <label className="detail-duration-row">
            <span>Share duration</span>
            <select value={duration} onChange={(event) => onDuration(event.target.value as DurationOption)}>
              <option value="until-off">Until I turn it off</option>
              <option value="1-hour">1 hour</option>
              <option value="8-hours">8 hours</option>
            </select>
          </label>

          <div className="detail-row">
            <span className="detail-row-icon"><Heart size={19} /></span>
            <div className="detail-row-text">
              <strong>About {contact.profile?.displayName || "Friend"}</strong>
              <small>
                @{contact.profile?.username || "circle"}
                {contact.sharingWithMe?.sos && sharingMe ? " · SOS active" : " · Trusted circle"}
              </small>
            </div>
          </div>
        </div>

        <div className="detail-actions">
          <button type="button" className="button button-soft-blue" onClick={onPing}>
            <MapPin size={17} /> Send I&apos;m Here Ping
          </button>
          <button type="button" className="button button-outline-blue" onClick={onViewOnMap}>
            <Navigation size={17} /> View on Map
          </button>
        </div>
      </div>

      <SkylineSilhouette />
    </section>
  );
}

function Switch({ checked, onChange, label }: { checked: boolean; onChange: () => void; label: string }) {
  return (
    <button className={`switch ${checked ? "switch-on" : ""}`} type="button" role="switch" aria-checked={checked} aria-label={label} onClick={onChange}>
      <span />
    </button>
  );
}

function ContactRow({ contact, myPosition, now, onSelect, onShare }: {
  contact: CircleContact;
  myPosition: LiveLocation | null;
  now: number;
  onSelect: () => void;
  onShare: (enabled: boolean) => void;
}) {
  const incoming = isShareActive(contact.sharingWithMe, now);
  const distance = incoming && myPosition && contact.location
    ? formatDistance(distanceMeters(myPosition, contact.location))
    : null;
  const name = contact.profile?.displayName || "Loading…";
  const latest = contact.location?.updatedAt || null;
  const status = incoming
    ? contact.location ? formatLastSeen(latest) : "Sharing · waiting for location"
    : contact.ping && contact.ping.expiresAt.toMillis() > now
      ? "Sent you a one-time check-in"
    : contact.sharingWithMe?.enabled ? "Sharing expired" : "Not sharing with you";

  return (
    <article className="contact-row">
      <button className="contact-person" onClick={onSelect}>
        <span className="avatar-wrap"><Avatar profile={contact.profile} size="medium" /><span className={`presence-dot ${incoming && contact.location && now - timestampFrom(latest) < 30_000 ? "presence-live" : ""}`} /></span>
        <span className="contact-label"><strong>{name}{contact.sharingWithMe?.sos && incoming ? " · SOS" : ""}</strong><small>{status}</small></span>
        {distance && <em className="contact-distance">{distance}</em>}
      </button>
      <div className="share-toggle-label" title={`Share your location with ${name}`}>
        <span>Share mine</span>
        <Switch
          checked={isShareActive(contact.sharingWithThem, now)}
          onChange={() => onShare(!isShareActive(contact.sharingWithThem, now))}
          label={`Share your location with ${name}`}
        />
      </div>
    </article>
  );
}

function ContactCard({ contact, now, duration, onDuration, onShare, onPing, onOpenDetail, onSelect, onRemove, onBlock }: {
  contact: CircleContact;
  now: number;
  duration: DurationOption;
  onDuration: (duration: DurationOption) => void;
  onShare: (enabled: boolean) => void;
  onPing: () => void;
  onOpenDetail: () => void;
  onSelect: () => void;
  onRemove: () => void;
  onBlock: () => void;
}) {
  const sharingMine = isShareActive(contact.sharingWithThem, now);
  const sharingMe = isShareActive(contact.sharingWithMe, now);
  const [menuOpen, setMenuOpen] = useState(false);
  return (
    <article className={`contact-card ${contact.sharingWithMe?.sos && sharingMe ? "contact-card-sos" : ""}`}>
      <div className="contact-card-heading">
        <button className="contact-card-identity" onClick={onOpenDetail}><Avatar profile={contact.profile} size="medium" /><span><strong>{contact.profile?.displayName || "Loading…"}</strong><small>@{contact.profile?.username || "…"}</small></span></button>
        <button className="more-button" aria-label={`More options for ${contact.profile?.displayName || "contact"}`} onClick={() => setMenuOpen((open) => !open)}><MoreVertical size={18} /></button>
        {menuOpen && <div className="contact-menu"><button onClick={() => { setMenuOpen(false); onRemove(); }}>Remove contact</button><button className="danger-text" onClick={() => { setMenuOpen(false); onBlock(); }}>Block contact</button></div>}
      </div>
      <div className="contact-location-line">
        <span className={`live-badge ${contact.location && now - timestampFrom(contact.location.updatedAt) < 30_000 && sharingMe ? "live-now" : ""}`}>
          <i />{sharingMe && contact.location ? formatLastSeen(contact.location.updatedAt) : sharingMe ? "Sharing · waiting for location" : "Not sharing with you"}
        </span>
        {contact.sharingWithMe?.sos && sharingMe && <strong className="sos-text">SOS Active</strong>}
      </div>
      {contact.location && sharingMe && (
        <div className="location-meta">
          <span><MapPin size={14} /> ±{Math.round(contact.location.accuracy)} m</span>
          <span>{contact.location.speed !== null && contact.location.speed > 0.5 ? "Moving" : "Stopped"}</span>
          {contact.location.battery !== null && <span>{Math.round(contact.location.battery * 100)}% battery</span>}
        </div>
      )}
      <div className="contact-sharing-control">
        <div><strong>Share my location with {contact.profile?.displayName || "this person"}</strong><small>Only they can see your live location.</small></div>
        <Switch checked={sharingMine} onChange={() => onShare(!sharingMine)} label={`Share your location with ${contact.profile?.displayName || "this person"}`} />
      </div>
      <label className="duration-select">Share duration
        <select value={duration} onChange={(event) => onDuration(event.target.value as DurationOption)}>
          <option value="until-off">Until I turn it off</option><option value="1-hour">1 hour</option><option value="8-hours">8 hours</option>
        </select>
      </label>
      <div className="contact-card-actions">
        <button className="button button-soft-blue" onClick={onPing}><MapPin size={15} /> I&apos;m here</button>
        <button className="button button-primary" onClick={onSelect}><Navigation size={15} /> View on map</button>
      </div>
    </article>
  );
}

function EmptyState({ icon, title, message, action, onAction }: {
  icon: ReactNode;
  title: string;
  message: string;
  action: string;
  onAction: () => void;
}) {
  return <div className="empty-state"><span className="empty-icon">{icon}</span><h2>{title}</h2><p>{message}</p><button className="button button-primary" onClick={onAction}>{action} <ArrowRight size={16} /></button></div>;
}
