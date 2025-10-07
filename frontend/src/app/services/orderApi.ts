import axios from 'axios';

export interface CreateOrderPayload {
  clientId: string;
  origin: string;
  destination: string;
  pickupWindowStart: string;
  pickupWindowEnd: string;
  cargoType: string;
  declaredValue: number;
  weight: number;
  volume: number;
  securityRequirements?: string;
}

export interface OrderResponse {
  id: string;
  status: string;
}

const http = axios.create({
  baseURL: '/api/v1',
  timeout: 4000,
  headers: {
    'Content-Type': 'application/json'
  }
});

http.interceptors.request.use((config) => {
  config.headers = config.headers ?? {};
  config.headers['X-Request-ID'] = crypto.randomUUID();
  return config;
});

const createOrder = async (payload: CreateOrderPayload): Promise<OrderResponse> => {
  const response = await http.post<OrderResponse>('/orders', payload);
  return response.data;
};

export const orderApi = {
  createOrder
};
