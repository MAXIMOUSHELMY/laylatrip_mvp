# HalaVoyage (GulfTrip) — Backend Handover Documentation

This document outlines the frontend architecture, API integration contracts, authentication flows, and configuration required for the backend engineering team.

---

## 1. Project Overview & Tech Stack

- **Framework**: React 19 (Create React App / `react-scripts 5.0.1`)
- **Routing**: `react-router-dom v7`
- **Styling**: `tailwindcss v3.4.19` + Google Fonts (`Manrope`, `Plus Jakarta Sans`) + Material Symbols Outlined
- **HTTP Client**: Centralized `axios` instance with request/response interceptors and bearer token injection.

---

## 2. Project Directory Structure

```text
src/
├── assets/                     # Static media
│   ├── images/                 # Image assets
│   └── icons/                  # Custom icons
├── components/
│   ├── common/                 # Reusable UI components
│   │   ├── AuthHeroPanel.jsx   # Hero banner for Sign In / Register
│   │   ├── PasswordField.jsx   # Password input with visibility toggle
│   │   ├── PhoneInput.jsx      # GCC country selector + phone input
│   │   ├── SocialAuthButtons.jsx # Google & Apple sign-in buttons
│   │   ├── SubmitButton.jsx    # Primary button with spinner loader state
│   │   └── index.js
│   └── layout/                 # Layout shell
│       ├── Header.jsx          # Top navbar, badges, language & currency
│       └── Footer.jsx          # Comprehensive 5-column footer + flybar
├── constants/
│   ├── index.js                # GCC codes, currencies, nav links, filters
│   └── mockData.js             # Deals, destinations, trending routes
├── context/
│   ├── AuthContext.jsx         # Global user session & token provider
│   └── index.js
├── hooks/
│   ├── useClickOutside.js      # Dropdown outside-click listener
│   └── useCountdown.js         # Countdown timer for OTP & deal timers
├── pages/
│   ├── HomePage/               # Main landing page
│   │   ├── BookingEngine.jsx   # Interactive search widget
│   │   ├── DealsSection.jsx    # Flash deal cards with countdown
│   │   ├── DestinationsSection.jsx # Popular destinations (grid/carousel)
│   │   ├── HeroSection.jsx     # Top hero banner & promo codes
│   │   ├── InstallmentBanner.jsx # Tamara/Tabby installment banner
│   │   ├── MobileAppCTA.jsx    # App Store / Google Play promo
│   │   ├── NewsletterSection.jsx # Email subscribe box
│   │   ├── PlatformFeatures.jsx # Gulf travel pillars
│   │   ├── ServicePillars.jsx  # Trust indicators (450+ airlines, etc.)
│   │   ├── TrendingRoutes.jsx  # Route pricing cards
│   │   ├── TravelStories.jsx   # Travel blog editorial cards
│   │   └── index.jsx           # Composed HomePage
│   ├── RegisterPage/           # Registration split-page
│   │   └── index.jsx
│   ├── SignInPage/             # Passwordless 2FA sign-in split-page
│   │   └── index.jsx
│   └── VerifyOTPPage/          # 6-digit OTP verification page
│       └── index.jsx
├── services/
│   ├── api.js                  # Centralized Axios instance with interceptors
│   ├── authService.js          # Authentication service calls & token storage
│   └── endpoints.js            # Centralized API endpoint routes
├── utils/
│   ├── formatters.js           # Email masking, countdown & currency formatting
│   └── validation.js           # Form validation rules & password strength score
├── App.js                      # Root router configuration
├── index.css                   # Tailwind v3 directives & custom fonts
└── index.js                    # React DOM entry point
```

---

## 3. Environment Variables

Create a `.env` file in the project root:

```env
# Base URL for Backend REST API
REACT_APP_API_URL=http://localhost:5000/api

# App Environment
REACT_APP_ENV=development
```

---

## 4. Authentication Flow

The application implements a modern **Passwordless 2FA Flow**:

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant FE as Frontend (/signin or /register)
    participant BE as Backend API
    participant OTP as /verify-otp

    Note over User,BE: Sign In Flow (Passwordless)
    User->>FE: Enters Email & Phone Number
    FE->>BE: POST /api/auth/signin { email, phone, rememberDevice }
    BE-->>FE: 200 OK { success: true, message: "OTP sent" }
    FE->>OTP: Redirect with state { email }
    User->>OTP: Enters 6-digit OTP code (Demo: 839201)
    OTP->>BE: POST /api/auth/verify-otp { email, code, type: "signin" }
    BE-->>OTP: 200 OK { success: true, token: "JWT...", user: {...} }
    OTP->>FE: Stores token in localStorage & redirects to /

    Note over User,BE: Registration Flow
    User->>FE: Enters Name, Email, Phone, Password
    FE->>BE: POST /api/auth/register { fullName, email, phone, password }
    BE-->>FE: 200 OK { success: true, message: "User created" }
    FE->>OTP: Redirect with state { email }
```

---

## 5. API Endpoints & Contract Specifications

### 5.1 Authentication (`src/services/authService.js`)

#### `POST /auth/signin`
- **Request Body**:
  ```json
  {
    "email": "sarah.mansoor@example.com",
    "phone": "+966501234567",
    "rememberDevice": true
  }
  ```
- **Response `(200 OK)`**:
  ```json
  {
    "success": true,
    "message": "OTP verification code sent successfully."
  }
  ```

#### `POST /auth/register`
- **Request Body**:
  ```json
  {
    "fullName": "Sarah Al-Mansoor",
    "email": "sarah.mansoor@example.com",
    "phone": "+966501234567",
    "password": "Password123!"
  }
  ```
- **Response `(201 Created)`**:
  ```json
  {
    "success": true,
    "message": "Registration successful. Please verify your email.",
    "userId": "usr_99214a"
  }
  ```

#### `POST /auth/verify-otp`
- **Request Body**:
  ```json
  {
    "email": "sarah.mansoor@example.com",
    "code": "839201",
    "type": "signin"
  }
  ```
- **Response `(200 OK)`**:
  ```json
  {
    "success": true,
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "user": {
      "id": "usr_99214a",
      "email": "sarah.mansoor@example.com",
      "name": "Sarah Al-Mansoor"
    }
  }
  ```

#### `POST /auth/resend-otp`
- **Request Body**:
  ```json
  {
    "email": "sarah.mansoor@example.com",
    "type": "signin"
  }
  ```

---

### 5.2 Flight & Search Services (`src/services/api.js`)

#### `GET /flights/search`
- **Query Parameters**:
  - `from` (string): Origin airport code (e.g. `RUH`)
  - `to` (string): Destination airport code (e.g. `DXB`)
  - `departDate` (string): ISO or format date
  - `returnDate` (string, optional): For round trips
  - `tripType` (string): `round` | `oneway` | `multi`
  - `cabinClass` (string): `Economy` | `Premium Economy` | `Business` | `First Class`
  - `directOnly` (boolean): `true` | `false`
  - `passengers` (number)

#### `GET /flights/trending`
- **Response `(200 OK)`**:
  ```json
  [
    {
      "id": 1,
      "from": "RUH",
      "to": "DXB",
      "fromCity": "Riyadh",
      "toCity": "Dubai",
      "airline": "Saudia",
      "flightPrice": 680,
      "hotelPrice": 450,
      "totalPrice": 1130
    }
  ]
  ```

#### `GET /deals`
- **Query Parameter**: `?category=all|flights|luxury|gcc`
- **Response `(200 OK)`**:
  ```json
  [
    {
      "id": 1,
      "image": "https://...",
      "badge": "Hot Deal",
      "save": "-30%",
      "city": "Dubai",
      "title": "Dubai Luxury Weekender",
      "description": "3 nights at a 5-star resort...",
      "price": 2899,
      "currency": "SAR",
      "promoCode": "HALA20",
      "category": "luxury"
    }
  ]
  ```

---

## 6. How to Run the Project

### Prerequisites
- Node.js (v18 or newer recommended)
- npm or pnpm

### Development Server
```bash
npm install
npm start
```
Starts development server at `http://localhost:3000`.

### Production Build
```bash
npm run build
```
Generates production-ready bundled assets inside `/build`.

---

## 7. Security & Compliance Notes
1. **Bearer Token Injection**: Any authenticated endpoint will automatically receive `Authorization: Bearer <token>` through Axios interceptors once saved.
2. **Error Standards**: Any HTTP response status outside 2xx is mapped to `{ status: number, message: string, data: any }` and surfaced gracefully on the UI.
