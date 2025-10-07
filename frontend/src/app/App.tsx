import { AppLayout } from './frontend/AppLayout';
import { OrdersPage } from './features/orders/OrdersPage';

export const App = () => {
  return (
    <AppLayout>
      <OrdersPage />
    </AppLayout>
  );
};
