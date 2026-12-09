import type { Timestamp } from "firebase/firestore";

export interface UserProfile {
  displayName: string;
  username: string;
  photoURL: string | null;
  sharingPaused: boolean;
  createdAt?: Timestamp;
}

export interface ShareSettings {
  ownerUid: string;
  viewerUid: string;
  enabled: boolean;
  expiresAt: Timestamp | null;
  sos: boolean;
  updatedAt?: Timestamp;
}

export interface LiveLocation {
  lat: number;
  lng: number;
  accuracy: number;
  speed: number | null;
  heading: number | null;
  battery: number | null;
  updatedAt: Timestamp | Date | null;
}

export interface LivePing extends LiveLocation {
  ownerUid: string;
  viewerUid: string;
  expiresAt: Timestamp;
}

export interface CircleContact {
  uid: string;
  profile: UserProfile | null;
  sharingWithMe: ShareSettings | null;
  sharingWithThem: ShareSettings | null;
  location: LiveLocation | null;
  ping: LivePing | null;
  trail: Array<[number, number]>;
}

export interface SavedPlace {
  id: string;
  name: string;
  lat: number;
  lng: number;
  radius: number;
}

export type AppScreen = "map" | "contacts" | "invite" | "settings" | "privacy";

export function connectionId(firstUid: string, secondUid: string): string {
  return [firstUid, secondUid].sort().join("__");
}

export function sharingId(ownerUid: string, viewerUid: string): string {
  return `${ownerUid}__${viewerUid}`;
}

export function blockId(blockerUid: string, blockedUid: string): string {
  return `${blockerUid}__${blockedUid}`;
}

export function timestampMillis(value: LiveLocation["updatedAt"] | Timestamp | null | undefined): number {
  if (!value) return 0;
  if (value instanceof Date) return value.getTime();
  if (typeof value === "object" && "toMillis" in value) return value.toMillis();
  return 0;
}

export function isShareActive(share: ShareSettings | null, now = Date.now()): boolean {
  if (!share?.enabled) return false;
  if (!share.expiresAt) return true;
  return share.expiresAt.toMillis() > now;
}

export function distanceMeters(
  first: Pick<LiveLocation, "lat" | "lng">,
  second: Pick<LiveLocation, "lat" | "lng">
): number {
  const radians = (degrees: number) => degrees * Math.PI / 180;
  const latitudeDelta = radians(second.lat - first.lat);
  const longitudeDelta = radians(second.lng - first.lng);
  const a = Math.sin(latitudeDelta / 2) ** 2
    + Math.cos(radians(first.lat)) * Math.cos(radians(second.lat))
    * Math.sin(longitudeDelta / 2) ** 2;
  return 6_371_000 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export function formatDistance(meters: number): string {
  if (meters < 1000) return `${Math.round(meters)} m away`;
  return `${(meters / 1000).toFixed(meters >= 10_000 ? 0 : 1)} km away`;
}

export function formatLastSeen(updatedAt: LiveLocation["updatedAt"]): string {
  const updatedAtMs = timestampMillis(updatedAt);
  if (!updatedAtMs) return "Waiting for update";
  const elapsed = Math.max(0, Date.now() - updatedAtMs);
  if (elapsed < 30_000) return "Live";
  const minutes = Math.floor(elapsed / 60_000);
  if (minutes < 1) return "Last seen less than a minute ago";
  if (minutes < 60) return `Last seen ${minutes} min ago`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) return `Last seen ${hours} hr ago`;
  return `Last seen ${Math.floor(hours / 24)} days ago`;
}

export function locationCoordinates(position: {
  coords: {
    latitude: number;
    longitude: number;
    accuracy: number;
    speed?: number | null;
    heading?: number | null;
  };
}): LiveLocation {
  return {
    lat: position.coords.latitude,
    lng: position.coords.longitude,
    accuracy: position.coords.accuracy,
    speed: position.coords.speed ?? null,
    heading: position.coords.heading ?? null,
    battery: null,
    updatedAt: new Date()
  };
}
