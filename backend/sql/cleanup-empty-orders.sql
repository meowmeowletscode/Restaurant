-- Remove orphan empty orders (fixes tables stuck as OCCUPIED from old behaviour)
USE orderup;

UPDATE dining_tables dt SET status = 'FREE'
WHERE status <> 'FREE'
  AND NOT EXISTS (
    SELECT 1 FROM order_items oi
    JOIN orders o ON o.id = oi.order_id
    WHERE o.table_id = dt.id AND o.status <> 'PAID'
  );

DELETE o FROM orders o
WHERE o.status <> 'PAID'
  AND NOT EXISTS (SELECT 1 FROM order_items oi WHERE oi.order_id = o.id);
