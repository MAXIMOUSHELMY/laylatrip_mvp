import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import ChatbotWidget from './ChatbotWidget';
import auth from '../../services/authService';
import { listLaylaChats, readLaylaChat, createAskLaylaConversation, sendAskLaylaMessage } from '../../services/api';

jest.mock('react-router-dom', () => ({ useNavigate: () => jest.fn() }));
jest.mock('react-i18next', () => ({ useTranslation: () => ({ i18n: { language: 'en' } }) }));
jest.mock('../../services/authService', () => ({ getToken: jest.fn() }));
jest.mock('../../services/api', () => ({
  createAskLaylaConversation: jest.fn(),
  listLaylaChats: jest.fn(), readLaylaChat: jest.fn(),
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

test('resumes history in chronological order and separates new chats', async () => {
  auth.getToken.mockReturnValue('test');
  listLaylaChats.mockResolvedValue([12]);
  readLaylaChat.mockResolvedValue([
    { id: 4, role: 'assistant', text: 'Which dates?' },
    { id: 3, role: 'user', text: 'Cairo' },
  ]);
  sendAskLaylaMessage.mockResolvedValue({ text: 'Noted' });
  createAskLaylaConversation.mockResolvedValue({ id: 13 });
  render(<ChatbotWidget />);
  fireEvent.click(screen.getByLabelText('Open AI & Customer Support'));
  fireEvent.click(screen.getByText('History'));
  fireEvent.click(await screen.findByText('Chat #12'));
  await screen.findByText('Which dates?');
  expect(screen.getByRole('log').textContent).toMatch(/Cairo.*Which dates/);
  for (const id of [12, 13]) {
    fireEvent.change(screen.getByRole('textbox'), { target: { value: 'Tomorrow' } });
    fireEvent.click(screen.getByLabelText('Send'));
    await screen.findByText('Noted');
    expect(sendAskLaylaMessage).toHaveBeenLastCalledWith(id, 'Tomorrow');
    fireEvent.click(screen.getByText(/New chat/));
    expect(screen.queryByText('Cairo')).toBeNull();
  }
});

test('sorts prices within each currency and renders server comparisons', async () => {
  auth.getToken.mockReturnValue('test');
  createAskLaylaConversation.mockResolvedValue({ id: 9 });
  sendAskLaylaMessage.mockResolvedValue({ text: 'Options', offers: [
    { id: 'A', amount: 200, currency: 'USD', itinerary: { name: 'Garden' } },
    { id: 'B', amount: 10, currency: 'EUR', itinerary: { name: 'Palm' } },
    { id: 'C', amount: 120, currency: 'USD', itinerary: { name: 'Beach' } },
    { id: 'D', amount: 150, currency: 'USD', type: 'FLIGHT', itinerary: [{ origin: 'CAI', destination: 'DXB' }] },
  ], comparisons: [{ bestValue: { flight: 'D', hotel: 'C', total: 270, currency: 'USD' } }] });
  ask();
  fireEvent.change(await screen.findByRole('combobox'), { target: { value: 'price' } });
  expect(screen.getAllByRole('article').map(a => a.querySelector('strong').textContent))
    .toEqual(['Beach', 'Garden', 'Palm', 'Flight']);
  expect(screen.getByText(/270 USD/)).toBeInTheDocument();
  expect(screen.getByText('CAI → DXB')).toBeInTheDocument();
});

test('support does not invent a ticket', () => {
  render(<ChatbotWidget />);
  fireEvent.click(screen.getByLabelText('Open AI & Customer Support'));
  fireEvent.click(screen.getByText('Customer Support'));
  expect(screen.getByText(/No ticket is created/)).toBeInTheDocument();
  expect(screen.queryByRole('textbox')).toBeNull();
});
