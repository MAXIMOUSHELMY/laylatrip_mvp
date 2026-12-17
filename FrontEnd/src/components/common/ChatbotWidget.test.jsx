import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import ChatbotWidget from './ChatbotWidget';
import auth from '../../services/authService';
import { createAskLaylaConversation, sendAskLaylaMessage } from '../../services/api';

jest.mock('react-router-dom', () => ({ useNavigate: () => jest.fn() }));
jest.mock('react-i18next', () => ({ useTranslation: () => ({ i18n: { language: 'en' } }) }));
jest.mock('../../services/authService', () => ({ getToken: jest.fn() }));
jest.mock('../../services/api', () => ({
  createAskLaylaConversation: jest.fn(),
  sendAskLaylaMessage: jest.fn(),
}));

function ask() {
  render(<ChatbotWidget />);
  fireEvent.click(screen.getByLabelText('Open AI & Customer Support'));
  fireEvent.change(screen.getByRole('textbox'), { target: { value: 'hotel' } });
  fireEvent.click(screen.getByLabelText('Send'));
}

test('guest sees sign-in instead of invented hotel results', async () => {
  auth.getToken.mockReturnValue(null);
  ask();
  expect(await screen.findByText(/Sign in to ask/)).toBeInTheDocument();
  expect(createAskLaylaConversation).not.toHaveBeenCalled();
});

test('shows server offers and keeps supplier references off screen', async () => {
  auth.getToken.mockReturnValue('test');
  createAskLaylaConversation.mockResolvedValue({ id: 7 });
  sendAskLaylaMessage.mockResolvedValue({ text: 'Available', offers: [{
    id: 'H1', reference: 'supplier-private', itinerary: { name: 'Test Hotel' }, amount: 125, currency: 'USD',
  }] });
  ask();
  expect(await screen.findByText('Test Hotel')).toBeInTheDocument();
  expect(screen.getByText('125 USD')).toBeInTheDocument();
  expect(screen.queryByText(/supplier-private/)).toBeNull();
  expect(sendAskLaylaMessage).toHaveBeenCalledWith(7, 'hotel');
});

test('reports quota exhaustion without fallback offers', async () => {
  auth.getToken.mockReturnValue('test');
  createAskLaylaConversation.mockResolvedValue({ id: 8 });
  sendAskLaylaMessage.mockRejectedValue({ status: 429 });
  ask();
  expect(await screen.findByText(/Usage limit reached/)).toBeInTheDocument();
  expect(screen.queryByText(/verified hotels/i)).toBeNull();
});
