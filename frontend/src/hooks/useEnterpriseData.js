import { useCallback, useState } from 'react';

/**
 * Reusable async execution hook for enterprise WMS tabs, handling loading state,
 * toast notifications, and error message extraction uniformly.
 */
export function useAsyncAction(onToast, onSuccessRefresh) {
  const [busy, setBusy] = useState(false);

  const execute = useCallback(
    async (actionFn, successMessage) => {
      setBusy(true);
      try {
        const result = await actionFn();
        if (successMessage && onToast) {
          onToast(successMessage);
        }
        if (onSuccessRefresh) {
          await onSuccessRefresh();
        }
        return result;
      } catch (err) {
        const errMsg = err?.response?.data?.message || err?.message || 'Operation failed';
        if (onToast) {
          onToast(errMsg);
        }
        return null;
      } finally {
        setBusy(false);
      }
    },
    [onToast, onSuccessRefresh]
  );

  return { busy, execute };
}
