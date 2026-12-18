# LaylaTrip Auth Setup

## Real today
Email/password register+login, JWT refresh rotation, OTP verification and password reset exist in backend (BCrypt, PostgreSQL). They require SMTP env on Render: EMAIL_MODE, SMTP_HOST, SMTP_PORT=587, SMTP_USERNAME, SMTP_PASSWORD, SMTP_FROM, SMTP_SEND_APPROVED=true, OTP_HMAC_KEY_BASE64, EMAIL_OUTBOX_KEY_BASE64 (32-byte base64 each). Never commit values.

## Google OAuth (owner steps)
1. Google Cloud Console -> APIs & Services -> Credentials -> Create OAuth client ID (Web application).
2. Authorized JavaScript origins: https://laylatrip-mvp.vercel.app and preview origin https://laylatrip-mvp-git-feature-ask-layla-layla-trip.vercel.app and http://localhost:3000
3. Authorized redirect URIs: <origin>/oauth/callback?provider=google for each origin above (exact match).
4. Vercel env (Production+Preview): REACT_APP_GOOGLE_CLIENT_ID=<client id>. Render env: GOOGLE_CLIENT_ID, GOOGLE_CLIENT_SECRET, GOOGLE_REDIRECT_URI. Redeploy both.
5. Backend code exchange endpoint /api/auth/oauth/google/callback still must be implemented/verified before enabling in production; frontend button stays disabled until REACT_APP_GOOGLE_CLIENT_ID is set and never simulates login.

## Apple
Hidden until REACT_APP_APPLE_CLIENT_ID set. Requires Apple Developer Program: App ID with Sign in with Apple, Services ID (APPLE_CLIENT_ID), Team ID, Key ID + .p8 private key (APPLE_PRIVATE_KEY, Render only), redirect URI <origin>/oauth/callback?provider=apple.


## Email to any recipient (free)
Resend without a verified domain only sends to the account owner. Free alternative: Brevo (300/day) with a single verified sender, no domain needed: verify sender in Brevo, complete account/phone verification, create API key, then set EMAIL_MODE=brevo, BREVO_API_KEY (secret, Render only), SMTP_FROM='LaylaTrip <verified-sender>', SMTP_SEND_APPROVED=true. Long term: verify an owned domain in Resend/Brevo for deliverability.
