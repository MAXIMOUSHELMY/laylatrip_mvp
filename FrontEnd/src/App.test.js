import './i18n/i18n';
import { render, screen } from '@testing-library/react';
import App from './App';

// CRA's Jest resolver cannot load the react-router/dom subpath used by the v7 re-export.
jest.mock('react-router-dom', () => {
  global.TextEncoder = require('util').TextEncoder;
  return require('react-router');
});
jest.mock('./pages/HomePage', () => () => <main>Flight search</main>);
jest.mock('axios', () => ({ create: () => ({
  interceptors: { request: { use: jest.fn() }, response: { use: jest.fn() } },
}) }));

test('mounts Ask Layla alongside the flights page', () => {
  window.history.replaceState({}, '', '/flights');
  render(<App />);
  expect(screen.getByText('Flight search')).toBeInTheDocument();
  expect(screen.getByLabelText('Open AI & Customer Support')).toBeInTheDocument();
});
