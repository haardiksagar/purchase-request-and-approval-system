-- =====================================================================
-- Seeded History 1: ORDERED (Full golden path: Manager -> Procurement -> PO)
-- =====================================================================
WITH emp AS (SELECT id FROM app_user WHERE email = 'employee@strainx.test'),
     mgr AS (SELECT id FROM app_user WHERE email = 'manager@strainx.test'),
     prc AS (SELECT id FROM app_user WHERE email = 'procurement@strainx.test'),
     ins_pr AS (
         INSERT INTO purchase_request (
             requester_id, justification, status, total_amount, version, po_number, created_at, ordered_at
         )
         SELECT
             emp.id,
             'Taq polymerase and filtered tips needed for Q3 E. coli strain screening PCR batch.',
             'ORDERED',
             13150.00,
             3,
             'PO-2026-00001',
             NOW() - INTERVAL '5 days',
             NOW() - INTERVAL '2 days'
         FROM emp
         RETURNING id
     ),
     ins_items AS (
         INSERT INTO request_item (purchase_request_id, product_id, product_name, quantity, unit_price, line_total)
         SELECT ins_pr.id, p.id, p.name, v.qty, p.unit_price_inr, (p.unit_price_inr * v.qty)
         FROM ins_pr
         JOIN (VALUES ('STX-001', 2), ('STX-003', 1)) AS v(sku, qty) ON TRUE
         JOIN product p ON p.sku = v.sku
     )
INSERT INTO approval (purchase_request_id, approver_id, stage, decision, comment, created_at, decided_at)
SELECT ins_pr.id, mgr.id, 'MANAGER', 'APPROVED',
       'Approved for Q3 strain screening batch; within Bioprocess R&D budget.',
       NOW() - INTERVAL '5 days', NOW() - INTERVAL '4 days'
FROM ins_pr, mgr
UNION ALL
SELECT ins_pr.id, prc.id, 'PROCUREMENT', 'APPROVED',
       'Stock confirmed with BioGenix and Tarsons. Cleared for PO generation.',
       NOW() - INTERVAL '4 days', NOW() - INTERVAL '3 days'
FROM ins_pr, prc;

-- =====================================================================
-- Seeded History 2: REJECTED (Rejected at Manager stage with comment)
-- =====================================================================
WITH emp AS (SELECT id FROM app_user WHERE email = 'employee@strainx.test'),
     mgr AS (SELECT id FROM app_user WHERE email = 'manager@strainx.test'),
     ins_pr AS (
         INSERT INTO purchase_request (
             requester_id, justification, status, total_amount, version, created_at
         )
         SELECT
             emp.id,
             'Requesting two additional digital micropipettes for bench 4 routine serial dilutions.',
             'REJECTED',
             28500.00,
             1,
             NOW() - INTERVAL '3 days'
         FROM emp
         RETURNING id
     ),
     ins_items AS (
         INSERT INTO request_item (purchase_request_id, product_id, product_name, quantity, unit_price, line_total)
         SELECT ins_pr.id, p.id, p.name, 2, p.unit_price_inr, (p.unit_price_inr * 2)
         FROM ins_pr
         JOIN product p ON p.sku = 'STX-007'
     )
INSERT INTO approval (purchase_request_id, approver_id, stage, decision, comment, created_at, decided_at)
SELECT ins_pr.id, mgr.id, 'MANAGER', 'REJECTED',
       'Bay 2 already has two calibrated 10-100 uL pipettes available. Please share those for this quarter.',
       NOW() - INTERVAL '3 days', NOW() - INTERVAL '2 days'
FROM ins_pr, mgr;
