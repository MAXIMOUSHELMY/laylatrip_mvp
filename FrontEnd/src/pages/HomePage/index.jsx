import React from 'react';
import Header from '../../components/layout/Header';
import Footer from '../../components/layout/Footer';
import { HeroSection } from './HeroSection';
import { BookingEngine } from './BookingEngine';
import { ServicePillars } from './ServicePillars';
import { DealsSection } from './DealsSection';
import { DestinationsSection } from './DestinationsSection';
import { TrendingRoutes } from './TrendingRoutes';
import { InstallmentBanner } from './InstallmentBanner';
import { TravelStories } from './TravelStories';
import { PlatformFeatures } from './PlatformFeatures';
import { MobileAppCTA } from './MobileAppCTA';
import { NewsletterSection } from './NewsletterSection';

/**
 * HomePage — Full landing page for LaylaTrip travel platform.
 * Composed of modular section components for maintainability and clean architecture.
 */
export default function HomePage() {
  const handleSearch = (searchParams) => {
    console.log('Search dispatched:', searchParams);
  };

  const handleNewsletterSubscribe = (email) => {
    console.log('Newsletter subscribe:', email);
  };

  return (
    <div className="min-h-screen bg-background">
      <Header />
      <HeroSection />
      <BookingEngine onSearch={handleSearch} />
      <ServicePillars />
      <DealsSection />
      <DestinationsSection />
      <TrendingRoutes />
      <InstallmentBanner />
      <TravelStories />
      <PlatformFeatures />
      <MobileAppCTA />
      <NewsletterSection onSubscribe={handleNewsletterSubscribe} />
      <Footer />
    </div>
  );
}
