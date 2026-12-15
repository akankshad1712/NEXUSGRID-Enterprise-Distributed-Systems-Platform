/**
 * Demo/sample data used when the backend is offline.
 * Every screen that displays these values labels them as DEMO DATA.
 */

export interface ServiceHealth {
  name: string;
  status: 'UP' | 'DOWN' | 'DEGRADED';
  latencyMs: number;
  port: number;
}

export interface OrderRow {
  orderId: string;
  customerId: string;
  sku: string;
  quantity: number;
  amount: number;
  status: string;
  createdAt: string;
}

export interface InventoryRow {
  sku: string;
  productName: string;
  available: number;
  reserved: number;
  netAvailable: number;
  reorderThreshold: number;
}

export interface EventStat {
  topic: string;
  produced: number;
  consumed: number;
  consumerLag: number;
  dlq: number;
}

export const demoServices: ServiceHealth[] = [
  { name: 'api-gateway',         status: 'UP', latencyMs: 12,  port: 8080 },
  { name: 'order-service',       status: 'UP', latencyMs: 23,  port: 8081 },
  { name: 'inventory-service',   status: 'UP', latencyMs: 18,  port: 8082 },
  { name: 'payment-service',    status: 'UP', latencyMs: 26,  port: 8083 },
  { name: 'notification-service',status: 'UP', latencyMs: 9,   port: 8084 },
  { name: 'kafka',              status: 'UP', latencyMs: 4,   port: 9092 },
  { name: 'redis',              status: 'UP', latencyMs: 2,   port: 6379 },
  { name: 'keycloak',           status: 'UP', latencyMs: 41,  port: 8180 },
];

export const demoOrders: OrderRow[] = Array.from({ length: 12 }).map((_, i) => ({
  orderId: `10${String(i).padStart(2, '0')}-f3c9-${i}`,
  customerId: `customer-${(i % 5) + 1}`,
  sku: `SKU-00${(i % 5) + 1}`,
  quantity: (i % 4) + 1,
  amount: 9.99 + i * 7.5,
  status: ['CONFIRMED', 'CONFIRMING_PAYMENT', 'CONFIRMING_INVENTORY', 'CANCELLED'][i % 4],
  createdAt: new Date(Date.now() - i * 3600_000).toISOString(),
}));

export const demoInventory: InventoryRow[] = [
  { sku: 'SKU-001', productName: 'Premium Widget Alpha',   available: 486, reserved: 14, netAvailable: 472, reorderThreshold: 50 },
  { sku: 'SKU-002', productName: 'Standard Component Beta', available: 921, reserved: 79, netAvailable: 842, reorderThreshold: 100 },
  { sku: 'SKU-003', productName: 'Enterprise Module Gamma', available: 182, reserved: 18, netAvailable: 164, reorderThreshold: 20 },
  { sku: 'SKU-004', productName: 'Nexus Connector Delta',   available: 704, reserved: 46, netAvailable: 658, reorderThreshold: 75 },
  { sku: 'SKU-005', productName: 'Grid Processor Epsilon',  available: 31,  reserved: 19, netAvailable: 12,  reorderThreshold: 10 },
];

export const demoEventStats: EventStat[] = [
  { topic: 'nexusgrid.order.created',            produced: 8421, consumed: 8421, consumerLag: 0,   dlq: 0 },
  { topic: 'nexusgrid.inventory.reserved',       produced: 8391, consumed: 8391, consumerLag: 0,   dlq: 0 },
  { topic: 'nexusgrid.inventory.reserve-failed',  produced: 30,    consumed: 30,    consumerLag: 0,   dlq: 0 },
  { topic: 'nexusgrid.payment.request',          produced: 8391, consumed: 8391, consumerLag: 0,   dlq: 0 },
  { topic: 'nexusgrid.payment.processed',        produced: 8391, consumed: 8389, consumerLag: 2,   dlq: 2 },
  { topic: 'nexusgrid.order.confirmed',          produced: 8310, consumed: 8310, consumerLag: 0,   dlq: 0 },
  { topic: 'nexusgrid.order.cancelled',          produced: 81,    consumed: 81,    consumerLag: 0,   dlq: 0 },
];

export const demoLatencySeries = Array.from({ length: 24 }).map((_, i) => ({
  t: `${String(i).padStart(2, '0')}:00`,
  p50: 40 + Math.sin(i / 3) * 8,
  p95: 120 + Math.cos(i / 2) * 30,
  err: Math.max(0, Math.sin(i / 4)) * 1.4,
}));

export const demoThroughputSeries = Array.from({ length: 24 }).map((_, i) => ({
  t: `${String(i).padStart(2, '0')}:00`,
  orders: 60 + Math.round(Math.abs(Math.sin(i / 2.5)) * 90),
  events: 180 + Math.round(Math.abs(Math.cos(i / 3)) * 220),
}));
