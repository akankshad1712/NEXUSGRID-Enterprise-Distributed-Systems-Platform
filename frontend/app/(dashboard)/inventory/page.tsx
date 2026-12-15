'use client';

import { useApi } from '@/lib/useApi';
import { demoInventory } from '@/lib/demo-data';
import { DataTable, DemoBadge, LoadingState, PageHeader, StatusBadge, type Column } from '@/components/ui';

interface InventoryRow {
  sku: string; productName: string; available: number; reserved: number;
  netAvailable: number; reorderThreshold: number;
}

export default function InventoryPage() {
  const result = useApi<InventoryRow[]>('/api/inventory', () => demoInventory);
  if (result.loading && !result.data) return <LoadingState />;
  const rows = result.data ?? demoInventory;

  const columns: Column<InventoryRow>[] = [
    { key: 'sku', header: 'SKU' },
    { key: 'productName', header: 'Product' },
    { key: 'available', header: 'Available' },
    { key: 'reserved', header: 'Reserved' },
    { key: 'netAvailable', header: 'Net available', render: (r) => String(r.netAvailable ?? r.available - r.reserved) },
    {
      key: 'reorderThreshold',
      header: 'Stock level',
      render: (r) => {
        const net = (r.netAvailable ?? r.available - r.reserved);
        return <StatusBadge status={net <= r.reorderThreshold ? 'DEGRADED' : 'UP'} />;
      },
    },
  ];

  return (
    <div>
      <PageHeader title="Inventory monitoring" subtitle="Durable per-SKU stock with reservation-safe concurrency (SELECT … FOR UPDATE)." />
      <div className="mb-6"><DemoBadge mode={result.mode} /></div>
      <DataTable rows={rows} columns={columns} searchPlaceholder="Filter SKUs…" emptyLabel="No inventory records — seed stock via POST /api/inventory/seed." />
    </div>
  );
}
