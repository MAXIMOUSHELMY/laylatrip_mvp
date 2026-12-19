import React from 'react';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import HomePage from './pages/HomePage';
import FlightResultsPage from './pages/FlightResultsPage';
import HotelsPage from './pages/HotelsPage';
import TransfersPage from './pages/TransfersPage';
import ActivitiesPage from './pages/ActivitiesPage';
import CruisesPage from './pages/CruisesPage';
import PackagesPage from './pages/PackagesPage';
import ManageBookingPage from './pages/ManageBookingPage';
import CheckoutPage from './pages/CheckoutPage';
import InfoPage from './pages/InfoPage';
import SignInPage from './pages/SignInPage';
import RegisterPage from './pages/RegisterPage';
import VerifyOTPPage from './pages/VerifyOTPPage';
import ForgotPasswordPage from './pages/ForgotPasswordPage';
import OAuthCallbackPage from './pages/OAuthCallbackPage';
import ChatbotWidget from './components/common/ChatbotWidget';

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/flights" element={<HomePage />} />
        <Route path="/flights/results" element={<FlightResultsPage />} />
        <Route path="/hotels" element={<HotelsPage />} />
        <Route path="/transfers" element={<TransfersPage />} />
        <Route path="/activities" element={<ActivitiesPage />} />
        <Route path="/cruises" element={<CruisesPage />} />
        <Route path="/packages" element={<PackagesPage />} />
        <Route path="/manage-booking" element={<ManageBookingPage />} />
        <Route path="/checkout" element={<CheckoutPage />} />
        <Route path="/signin" element={<SignInPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        <Route path="/reset-password" element={<ForgotPasswordPage />} />
        <Route path="/verify-otp" element={<VerifyOTPPage />} />
        <Route path="/oauth/callback" element={<OAuthCallbackPage />} />

        {/* Information, Support & Legal pages */}
        <Route path="/contact" element={<InfoPage pageKey="contact" />} />
        <Route path="/faq" element={<InfoPage pageKey="faq" />} />
        <Route path="/baggage" element={<InfoPage pageKey="baggage" />} />
        <Route path="/terms" element={<InfoPage pageKey="terms" />} />
        <Route path="/privacy" element={<InfoPage pageKey="privacy" />} />
        <Route path="/cookies" element={<InfoPage pageKey="cookies" />} />
        <Route path="/consumer-protection" element={<InfoPage pageKey="consumer-protection" />} />
        <Route path="/careers" element={<InfoPage pageKey="careers" />} />
        <Route path="/press" element={<InfoPage pageKey="press" />} />
        <Route path="/investors" element={<InfoPage pageKey="investors" />} />
        <Route path="/corporate" element={<InfoPage pageKey="corporate" />} />
      </Routes>
      <ChatbotWidget />
    </Router>
  );
}

export default App;
