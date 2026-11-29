import apiClient from './api';
import { ENDPOINTS } from './endpoints';

/**
 * TransferService
 * Handles private airport transfers, city-to-city rides, and quote verification
 * aligned with LaylaTrip backend /api/v1/transfers endpoints.
 */
export const transferService = {
  searchTransfers(params) {
    return apiClient.get(ENDPOINTS.TRANSFERS.SEARCH, { params });
  },

  getPopularRoutes() {
    return apiClient.get(ENDPOINTS.TRANSFERS.POPULAR);
  },

  quoteTransfer(payload) {
    return apiClient.post(ENDPOINTS.TRANSFERS.QUOTE, payload);
  },
};

export default transferService;
