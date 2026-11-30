/**
 * TransferService
 * Uses local curated catalog & routes since the current backend contract
 * does not expose /api/transfers endpoints.
 */
export const transferService = {
  searchTransfers() {
    return Promise.resolve(null);
  },

  getPopularRoutes() {
    return Promise.resolve([]);
  },

  quoteTransfer() {
    return Promise.reject(new Error('LOCAL_CATALOG'));
  },
};

export default transferService;
