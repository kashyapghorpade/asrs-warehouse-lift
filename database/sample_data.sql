USE asrs_warehouse;
INSERT INTO customers(customer_name,email) VALUES ('Aarav Sharma','aarav@example.com'),('Meera Patel','meera@example.com'),('Kabir Singh','kabir@example.com');
INSERT INTO warehouse_tiers(tier_id,tier_name) VALUES
(1,'Floor 1'),
(2,'Floor 2'),
(3,'Floor 3'),
(4,'Floor 4'),
(5,'Floor 5'),
(6,'Floor 6'),
(7,'Floor 7'),
(8,'Floor 8'),
(9,'Floor 9'),
(10,'Floor 10'),
(11,'Floor 11'),
(12,'Floor 12'),
(13,'Floor 13'),
(14,'Floor 14'),
(15,'Floor 15'),
(16,'Floor 16'),
(17,'Floor 17'),
(18,'Floor 18'),
(19,'Floor 19'),
(20,'Floor 20');
INSERT INTO storage_bins(bin_code,tier_id,max_units) VALUES
('T01-B01',1,100),('T01-B02',1,100),
('T02-B01',2,100),('T02-B02',2,100),
('T03-B01',3,100),('T03-B02',3,100),
('T04-B01',4,100),('T04-B02',4,100),
('T05-B01',5,100),('T05-B02',5,100),
('T06-B01',6,100),('T06-B02',6,100),
('T07-B01',7,100),('T07-B02',7,100),
('T08-B01',8,100),('T08-B02',8,100),
('T09-B01',9,100),('T09-B02',9,100),
('T10-B01',10,100),('T10-B02',10,100),
('T11-B01',11,100),('T11-B02',11,100),
('T12-B01',12,100),('T12-B02',12,100),
('T13-B01',13,100),('T13-B02',13,100),
('T14-B01',14,100),('T14-B02',14,100),
('T15-B01',15,100),('T15-B02',15,100),
('T16-B01',16,100),('T16-B02',16,100),
('T17-B01',17,100),('T17-B02',17,100),
('T18-B01',18,100),('T18-B02',18,100),
('T19-B01',19,100),('T19-B02',19,100),
('T20-B01',20,100),('T20-B02',20,100);
INSERT INTO products(sku,product_name,unit_weight_kg) VALUES
('SKU-LAP','Laptop',2.40),('SKU-KEY','Keyboard',0.75),('SKU-MOU','Wireless Mouse',0.20),('SKU-MON','Monitor',5.50),('SKU-HPH','Headphones',0.35),('SKU-CAM','Webcam',0.45),('SKU-USB','USB Hub',0.25),('SKU-CHA','Office Chair',8.00);
INSERT INTO inventory(product_id,bin_id,quantity)
SELECT p.product_id,b.bin_id,
CASE p.sku WHEN 'SKU-LAP' THEN 15 WHEN 'SKU-KEY' THEN 40 WHEN 'SKU-MOU' THEN 60 WHEN 'SKU-MON' THEN 12 WHEN 'SKU-HPH' THEN 25 WHEN 'SKU-CAM' THEN 30 WHEN 'SKU-USB' THEN 50 ELSE 10 END
FROM products p JOIN storage_bins b ON b.bin_code=CASE p.sku WHEN 'SKU-LAP' THEN 'T03-B01' WHEN 'SKU-KEY' THEN 'T05-B01' WHEN 'SKU-MOU' THEN 'T05-B02' WHEN 'SKU-MON' THEN 'T12-B01' WHEN 'SKU-HPH' THEN 'T18-B01' WHEN 'SKU-CAM' THEN 'T08-B01' WHEN 'SKU-USB' THEN 'T15-B01' ELSE 'T20-B01' END;
INSERT INTO orders(order_number,customer_id) VALUES ('ORD-DEMO-101',1),('ORD-DEMO-102',2),('ORD-DEMO-103',3);
INSERT INTO order_items(order_id,product_id,requested_quantity)
SELECT o.order_id,p.product_id,x.qty FROM
(SELECT 'ORD-DEMO-101' ord,'SKU-LAP' sku,2 qty UNION ALL SELECT 'ORD-DEMO-101','SKU-MOU',3 UNION ALL SELECT 'ORD-DEMO-102','SKU-KEY',2 UNION ALL SELECT 'ORD-DEMO-102','SKU-MON',1 UNION ALL SELECT 'ORD-DEMO-103','SKU-HPH',2 UNION ALL SELECT 'ORD-DEMO-103','SKU-LAP',1) x
JOIN orders o ON o.order_number=x.ord JOIN products p ON p.sku=x.sku;
