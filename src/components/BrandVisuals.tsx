export function BrandPinLogo({ size = 76 }: { size?: number }) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 96 104"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="pinGrad" x1="20" y1="6" x2="76" y2="86" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#1e8eff" />
          <stop offset="100%" stopColor="#085ee6" />
        </linearGradient>
      </defs>
      <ellipse cx="48" cy="88" rx="31" ry="8.5" stroke="#0b6ef6" strokeOpacity="0.22" strokeWidth="2.5" />
      <ellipse cx="48" cy="88" rx="19" ry="5" fill="#0b6ef6" fillOpacity="0.14" />
      <path
        d="M48 6C28.118 6 12 22.118 12 42c0 24.5 31.2 44.8 34.4 46.8a3.1 3.1 0 0 0 3.2 0C52.8 86.8 84 66.5 84 42 84 22.118 67.882 6 48 6Z"
        fill="url(#pinGrad)"
      />
      <circle cx="48" cy="40" r="22" fill="#ffffff" />
      {/* Center person */}
      <circle cx="48" cy="34.5" r="4.3" fill="#0b6ef6" />
      <path d="M40.8 48.5c0-4 3.2-7 7.2-7s7.2 3 7.2 7v1.5H40.8v-1.5Z" fill="#0b6ef6" />
      {/* Left person */}
      <circle cx="37.2" cy="36.8" r="3.2" fill="#0b6ef6" fillOpacity="0.9" />
      <path d="M32 48.5c0-3 2.3-5.3 5.2-5.3 1.1 0 2.1.3 3 .9-1.2 1.4-1.8 3.2-1.8 5.2v.7H32v-1.5Z" fill="#0b6ef6" fillOpacity="0.9" />
      {/* Right person */}
      <circle cx="58.8" cy="36.8" r="3.2" fill="#0b6ef6" fillOpacity="0.9" />
      <path d="M64 48.5c0-3-2.3-5.3-5.2-5.3-1.1 0-2.1.3-3 .9 1.2 1.4 1.8 3.2 1.8 5.2v.7H64v-1.5Z" fill="#0b6ef6" fillOpacity="0.9" />
    </svg>
  );
}

export function WelcomeMapIllustration() {
  return (
    <svg
      className="welcome-map-svg"
      viewBox="0 0 360 210"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      {/* Soft skyline backdrop */}
      <g fill="#bddaff" fillOpacity="0.45">
        <rect x="26" y="74" width="18" height="62" rx="2" />
        <rect x="48" y="54" width="22" height="82" rx="2" />
        <rect x="74" y="68" width="16" height="68" rx="2" />
        <rect x="96" y="42" width="24" height="94" rx="2" />
        <rect x="128" y="64" width="20" height="72" rx="2" />
        <rect x="212" y="58" width="22" height="78" rx="2" />
        <rect x="240" y="38" width="26" height="98" rx="2" />
        <rect x="272" y="62" width="18" height="74" rx="2" />
        <rect x="296" y="48" width="22" height="88" rx="2" />
        <rect x="322" y="72" width="16" height="64" rx="2" />
      </g>

      {/* Folded 3D paper map */}
      <g filter="url(#mapShadow)">
        <polygon points="32,126 106,104 106,178 32,196" fill="#edf4ff" />
        <polygon points="106,104 180,122 180,196 106,178" fill="#dcebff" />
        <polygon points="180,122 254,104 254,178 180,196" fill="#f4f8ff" />
        <polygon points="254,104 328,126 328,196 254,178" fill="#e1eeff" />
      </g>

      {/* Map road grid & parks */}
      <path d="M44 156 L106 138 L180 156 L254 138 L314 156" stroke="#ffffff" strokeWidth="6" strokeLinecap="round" />
      <path d="M74 118 L74 182 M142 114 L142 184 M218 114 L218 184 M286 118 L286 182" stroke="#ffffff" strokeWidth="4.5" strokeLinecap="round" />
      <polygon points="116,120 156,128 152,146 112,138" fill="#c7e8d8" fillOpacity="0.8" />
      <polygon points="200,124 238,116 244,136 204,144" fill="#c7e8d8" fillOpacity="0.75" />

      {/* Dashed connection path */}
      <path
        d="M84 134 C 118 170, 146 164, 180 132 C 212 104, 244 166, 278 142"
        stroke="#0b6ef6"
        strokeWidth="2.5"
        strokeDasharray="5 5"
        strokeLinecap="round"
      />

      {/* Central blue pin */}
      <ellipse cx="180" cy="134" rx="14" ry="4.5" fill="#0b6ef6" fillOpacity="0.22" />
      <path
        d="M180 56C163.431 56 150 69.431 150 86c0 20.4 26 42.6 28.6 44.6a2.3 2.3 0 0 0 2.8 0C184 128.6 210 106.4 210 86c0-16.569-13.431-30-30-30Z"
        fill="#0b6ef6"
      />
      <circle cx="180" cy="85" r="11" fill="#ffffff" />

      {/* Circle node badges (stylized contact pins) */}
      <g>
        <circle cx="84" cy="120" r="21" fill="#ffffff" stroke="#0b6ef6" strokeWidth="2.5" />
        <circle cx="84" cy="115" r="6" fill="#0b6ef6" fillOpacity="0.85" />
        <path d="M73 130c0-5 4.8-8.5 11-8.5s11 3.5 11 8.5" fill="#0b6ef6" fillOpacity="0.25" />
        <circle cx="99" cy="133" r="5" fill="#22bf72" stroke="#ffffff" strokeWidth="2" />
      </g>

      <g>
        <circle cx="226" cy="144" r="20" fill="#ffffff" stroke="#0b6ef6" strokeWidth="2.5" />
        <circle cx="226" cy="139" r="5.5" fill="#1762b9" fillOpacity="0.85" />
        <path d="M216 153c0-4.5 4.4-8 10-8s10 3.5 10 8" fill="#1762b9" fillOpacity="0.25" />
        <circle cx="240" cy="156" r="4.5" fill="#22bf72" stroke="#ffffff" strokeWidth="2" />
      </g>

      <g>
        <circle cx="284" cy="128" r="19" fill="#ffffff" stroke="#0b6ef6" strokeWidth="2.5" />
        <circle cx="284" cy="123" r="5.5" fill="#0b6ef6" fillOpacity="0.7" />
        <path d="M274 137c0-4.5 4.4-7.5 10-7.5s10 3 10 7.5" fill="#0b6ef6" fillOpacity="0.2" />
        <circle cx="297" cy="140" r="4.5" fill="#22bf72" stroke="#ffffff" strokeWidth="2" />
      </g>

      <defs>
        <filter id="mapShadow" x="22" y="98" width="316" height="110" filterUnits="userSpaceOnUse" colorInterpolationFilters="sRGB">
          <feDropShadow dx="0" dy="8" stdDeviation="6" floodColor="#134284" floodOpacity="0.14" />
        </filter>
      </defs>
    </svg>
  );
}

export function AuthBottomWave() {
  return (
    <svg
      className="auth-bottom-wave"
      viewBox="0 0 400 80"
      preserveAspectRatio="none"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <path d="M0 44 C 90 12, 220 72, 400 26 L 400 80 L 0 80 Z" fill="#9bc7ff" fillOpacity="0.35" />
      <path d="M0 56 C 120 28, 260 80, 400 44 L 400 80 L 0 80 Z" fill="#4696ff" fillOpacity="0.4" />
    </svg>
  );
}

export function SkylineSilhouette() {
  return (
    <svg
      className="detail-skyline"
      viewBox="0 0 400 110"
      preserveAspectRatio="none"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <path
        d="M0 110 V76 H22 V52 H44 V70 H62 V44 H88 V66 H108 V36 H134 V62 H152 V76 H170 L200 18 L230 76 H248 V48 H274 V68 H296 V40 H322 V62 H346 V50 H372 V74 H400 V110 Z"
        fill="#7db8ff"
        fillOpacity="0.32"
      />
      <path
        d="M0 110 V88 H34 V68 H56 V84 H84 V60 H108 V82 H142 V72 H178 L200 32 L222 72 H258 V66 H286 V84 H316 V58 H342 V82 H374 V68 H400 V110 Z"
        fill="#1676f3"
        fillOpacity="0.48"
      />
      <path d="M200 32 L187 110 H213 L200 32 Z" fill="#0b6ef6" fillOpacity="0.55" />
    </svg>
  );
}
