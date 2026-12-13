DROP DATABASE IF EXISTS tiw_configurator;
CREATE DATABASE tiw_configurator
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE tiw_configurator;

CREATE TABLE app_user (
  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  city VARCHAR(120) NOT NULL,
  address VARCHAR(180) NOT NULL,
  birth_date DATE NOT NULL,
  role ENUM('SUPPLIER', 'CLIENT') NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_app_user_username (username)
);

CREATE TABLE sku (
  code VARCHAR(32) NOT NULL,
  name VARCHAR(120) NOT NULL,
  photo VARCHAR(512) NULL,
  technical_description TEXT NULL,
  price DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (code),
  CONSTRAINT chk_sku_code_integer CHECK (code REGEXP '^[0-9]+$'),
  CONSTRAINT chk_sku_price_non_negative CHECK (price >= 0)
);

CREATE TABLE product (
  code VARCHAR(32) NOT NULL,
  name VARCHAR(120) NOT NULL,
  type ENUM('SIMPLE', 'COMPOSITE') NOT NULL,
  description TEXT NULL,
  min_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  max_price DECIMAL(12,2) NOT NULL DEFAULT 0,
  PRIMARY KEY (code),
  CONSTRAINT chk_product_code_integer CHECK (code REGEXP '^[0-9]+$'),
  CONSTRAINT chk_product_min_price_non_negative CHECK (min_price >= 0),
  CONSTRAINT chk_product_max_price_non_negative CHECK (max_price >= 0),
  CONSTRAINT chk_product_price_interval CHECK (max_price >= min_price)
);

CREATE TABLE product_sku (
  product_code VARCHAR(32) NOT NULL,
  sku_code VARCHAR(32) NOT NULL,
  PRIMARY KEY (product_code, sku_code),
  CONSTRAINT fk_product_sku_product
    FOREIGN KEY (product_code) REFERENCES product(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_product_sku_sku
    FOREIGN KEY (sku_code) REFERENCES sku(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE product_child (
  parent_product_code VARCHAR(32) NOT NULL,
  child_product_code VARCHAR(32) NOT NULL,
  PRIMARY KEY (child_product_code),
  UNIQUE KEY uq_product_child_pair (parent_product_code, child_product_code),
  CONSTRAINT fk_product_child_parent
    FOREIGN KEY (parent_product_code) REFERENCES product(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_product_child_child
    FOREIGN KEY (child_product_code) REFERENCES product(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE configuration (
  id BIGINT NOT NULL AUTO_INCREMENT,
  client_user_id BIGINT NOT NULL,
  name VARCHAR(120) NOT NULL,
  root_product_code VARCHAR(32) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  CONSTRAINT fk_configuration_client
    FOREIGN KEY (client_user_id) REFERENCES app_user(id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_configuration_root_product
    FOREIGN KEY (root_product_code) REFERENCES product(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE configuration_item (
  configuration_id BIGINT NOT NULL,
  simple_product_code VARCHAR(32) NOT NULL,
  selected_sku_code VARCHAR(32) NOT NULL,
  selected_price DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (configuration_id, simple_product_code),
  CONSTRAINT fk_configuration_item_configuration
    FOREIGN KEY (configuration_id) REFERENCES configuration(id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_configuration_item_simple_product
    FOREIGN KEY (simple_product_code) REFERENCES product(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT fk_configuration_item_sku
    FOREIGN KEY (selected_sku_code) REFERENCES sku(code)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  CONSTRAINT chk_configuration_item_price_non_negative CHECK (selected_price >= 0)
);

DELIMITER $$

CREATE PROCEDURE sp_assert_product_child_link(IN p_parent VARCHAR(32), IN p_child VARCHAR(32))
BEGIN
  DECLARE v_parent_type ENUM('SIMPLE', 'COMPOSITE');
  DECLARE v_cursor VARCHAR(32);
  DECLARE v_next VARCHAR(32);
  DECLARE v_parent_depth INT DEFAULT 1;
  DECLARE v_child_height INT DEFAULT 1;

  IF p_parent = p_child THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Parent and child must be different';
  END IF;

  SELECT p.type
  INTO v_parent_type
  FROM product p
  WHERE p.code = p_parent;

  IF v_parent_type IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Parent product does not exist';
  END IF;

  IF v_parent_type <> 'COMPOSITE' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only COMPOSITE products can have children';
  END IF;

  SET v_cursor = p_parent;

  check_ancestors: LOOP
    SET v_next = NULL;
    SELECT pc.parent_product_code
    INTO v_next
    FROM product_child pc
    WHERE pc.child_product_code = v_cursor
    LIMIT 1;

    IF v_next IS NULL THEN
      LEAVE check_ancestors;
    END IF;

    SET v_parent_depth = v_parent_depth + 1;

    IF v_parent_depth > 4 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Existing hierarchy already exceeds max depth 4';
    END IF;

    IF v_next = p_child THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hierarchy would become cyclic';
    END IF;

    SET v_cursor = v_next;
  END LOOP;

  IF v_parent_depth >= 4 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hierarchy depth would exceed max depth 4';
  END IF;

  WITH RECURSIVE subtree(code, depth_level) AS (
    SELECT p_child AS code, 1 AS depth_level
    UNION ALL
    SELECT pc.child_product_code, st.depth_level + 1
    FROM product_child pc
    JOIN subtree st ON st.code = pc.parent_product_code
  )
  SELECT COALESCE(MAX(st.depth_level), 1)
  INTO v_child_height
  FROM subtree st;

  IF v_parent_depth + v_child_height > 4 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Hierarchy depth would exceed max depth 4';
  END IF;
END$$

CREATE PROCEDURE sp_delete_configurations_impacted_by_product(IN p_product_code VARCHAR(32))
BEGIN
  WITH RECURSIVE ancestors(code) AS (
    SELECT p_product_code AS code
    UNION ALL
    SELECT pc.parent_product_code
    FROM product_child pc
    JOIN ancestors a ON a.code = pc.child_product_code
  )
  DELETE c
  FROM configuration c
  JOIN ancestors a ON a.code = c.root_product_code;
END$$

CREATE TRIGGER trg_product_sku_before_insert
BEFORE INSERT ON product_sku
FOR EACH ROW
BEGIN
  DECLARE v_type ENUM('SIMPLE', 'COMPOSITE');

  SELECT p.type INTO v_type
  FROM product p
  WHERE p.code = NEW.product_code;

  IF v_type <> 'SIMPLE' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'A SKU can be linked only to SIMPLE products';
  END IF;
END$$

CREATE TRIGGER trg_product_sku_before_update
BEFORE UPDATE ON product_sku
FOR EACH ROW
BEGIN
  DECLARE v_type ENUM('SIMPLE', 'COMPOSITE');

  SELECT p.type INTO v_type
  FROM product p
  WHERE p.code = NEW.product_code;

  IF v_type <> 'SIMPLE' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'A SKU can be linked only to SIMPLE products';
  END IF;
END$$

CREATE TRIGGER trg_product_child_before_insert
BEFORE INSERT ON product_child
FOR EACH ROW
BEGIN
  CALL sp_assert_product_child_link(NEW.parent_product_code, NEW.child_product_code);
END$$

CREATE TRIGGER trg_product_child_before_update
BEFORE UPDATE ON product_child
FOR EACH ROW
BEGIN
  CALL sp_assert_product_child_link(NEW.parent_product_code, NEW.child_product_code);
END$$

CREATE TRIGGER trg_configuration_before_insert
BEFORE INSERT ON configuration
FOR EACH ROW
BEGIN
  DECLARE v_role ENUM('SUPPLIER', 'CLIENT');

  SELECT u.role INTO v_role
  FROM app_user u
  WHERE u.id = NEW.client_user_id;

  IF v_role IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Client user does not exist';
  END IF;

  IF v_role <> 'CLIENT' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Only CLIENT users can create configurations';
  END IF;
END$$

CREATE TRIGGER trg_configuration_item_before_insert
BEFORE INSERT ON configuration_item
FOR EACH ROW
BEGIN
  DECLARE v_simple_type ENUM('SIMPLE', 'COMPOSITE');
  DECLARE v_is_linked INT DEFAULT 0;
  DECLARE v_root VARCHAR(32);
  DECLARE v_in_tree INT DEFAULT 0;
  DECLARE v_price DECIMAL(12,2);

  SELECT p.type INTO v_simple_type
  FROM product p
  WHERE p.code = NEW.simple_product_code;

  IF v_simple_type <> 'SIMPLE' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Configuration item must reference a SIMPLE product';
  END IF;

  SELECT COUNT(*) INTO v_is_linked
  FROM product_sku ps
  WHERE ps.product_code = NEW.simple_product_code
    AND ps.sku_code = NEW.selected_sku_code;

  IF v_is_linked = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Selected SKU is not linked to the selected SIMPLE product';
  END IF;

  SELECT c.root_product_code INTO v_root
  FROM configuration c
  WHERE c.id = NEW.configuration_id;

  IF v_root IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Configuration not found';
  END IF;

  WITH RECURSIVE tree(code) AS (
    SELECT v_root AS code
    UNION ALL
    SELECT pc.child_product_code
    FROM product_child pc
    JOIN tree t ON t.code = pc.parent_product_code
  )
  SELECT COUNT(*) INTO v_in_tree
  FROM tree t
  WHERE t.code = NEW.simple_product_code;

  IF v_in_tree = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Simple product is not part of the root product hierarchy';
  END IF;

  SELECT s.price INTO v_price
  FROM sku s
  WHERE s.code = NEW.selected_sku_code;

  IF v_price IS NULL OR v_price < 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Invalid SKU price';
  END IF;

  SET NEW.selected_price = v_price;
END$$

CREATE TRIGGER trg_configuration_item_before_update
BEFORE UPDATE ON configuration_item
FOR EACH ROW
BEGIN
  DECLARE v_is_linked INT DEFAULT 0;
  DECLARE v_price DECIMAL(12,2);

  SELECT COUNT(*) INTO v_is_linked
  FROM product_sku ps
  WHERE ps.product_code = NEW.simple_product_code
    AND ps.sku_code = NEW.selected_sku_code;

  IF v_is_linked = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Selected SKU is not linked to the selected SIMPLE product';
  END IF;

  SELECT s.price INTO v_price
  FROM sku s
  WHERE s.code = NEW.selected_sku_code;

  IF v_price IS NULL OR v_price < 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Invalid SKU price';
  END IF;

  SET NEW.selected_price = v_price;
END$$

CREATE TRIGGER trg_product_sku_after_delete
AFTER DELETE ON product_sku
FOR EACH ROW
BEGIN
  DELETE c
  FROM configuration c
  JOIN configuration_item ci ON ci.configuration_id = c.id
  WHERE ci.simple_product_code = OLD.product_code
    AND ci.selected_sku_code = OLD.sku_code;

  CALL sp_delete_configurations_impacted_by_product(OLD.product_code);
END$$

CREATE TRIGGER trg_product_child_after_delete
AFTER DELETE ON product_child
FOR EACH ROW
BEGIN
  CALL sp_delete_configurations_impacted_by_product(OLD.parent_product_code);
END$$

CREATE TRIGGER trg_product_after_delete
AFTER DELETE ON product
FOR EACH ROW
BEGIN
  CALL sp_delete_configurations_impacted_by_product(OLD.code);
END$$

DELIMITER ;

USE tiw_configurator;

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE configuration_item;
TRUNCATE TABLE configuration;
TRUNCATE TABLE product_child;
TRUNCATE TABLE product_sku;
TRUNCATE TABLE product;
TRUNCATE TABLE sku;
TRUNCATE TABLE app_user;
SET FOREIGN_KEY_CHECKS = 1;

INSERT INTO app_user(username, password_hash, first_name, last_name, city, address, birth_date, role) VALUES
('supplier', 'pbkdf2$65536$ASNFZ4mrze8QMlR2mLrc/g==$4KNUMb2Eg2EbI/+0Pz+xdnewunQeJUwcpqb8B4KBJeE=', 'Marco', 'Bianchi', 'Milano', 'Via Giuseppe Verdi 12', '1984-03-18', 'SUPPLIER'),
('client',   'pbkdf2$65536$/ty6mHZUMhDvzauJZ0UjAQ==$RVQQeGfAgvf/lEY4jaYm+l4w6u+1VjSSzVVSLA0bDYg=', 'Luca',  'Rossi',   'Torino', 'Corso Francia 88',       '1998-07-04', 'CLIENT'),
('client2',  'pbkdf2$65536$/ty6mHZUMhDvzauJZ0UjAQ==$RVQQeGfAgvf/lEY4jaYm+l4w6u+1VjSSzVVSLA0bDYg=', 'Giulia','Verdi',   'Bologna','Via Santo Stefano 42',    '1996-11-21', 'CLIENT');

INSERT INTO sku(code, name, photo, technical_description, price) VALUES
('1001', 'Intel Core i5', 'https://img.demo/cpu-i5.jpg', 'Desktop CPU, balanced performance', 229.00),
('1002', 'AMD Ryzen 5', 'https://img.demo/cpu-r5.jpg', 'Desktop CPU, efficient 6 core', 239.00),
('1003', 'AMD Ryzen 7', 'https://img.demo/cpu-r7.jpg', 'Desktop CPU, higher multithread performance', 329.00),
('1004', '16GB DDR5', 'https://img.demo/ram-16.jpg', 'Dual channel memory kit', 89.00),
('1005', '32GB DDR5', 'https://img.demo/ram-32.jpg', 'Dual channel memory kit, creator grade', 159.00),
('1006', 'RTX 4060', 'https://img.demo/gpu-4060.jpg', 'Dedicated GPU for 1080p gaming', 319.00),
('1007', 'RTX 4070', 'https://img.demo/gpu-4070.jpg', 'Dedicated GPU for 1440p workloads', 589.00),
('1008', 'SSD NVMe 1TB', 'https://img.demo/ssd-1t.jpg', 'PCIe NVMe solid state drive', 99.00),
('1009', 'SSD NVMe 2TB', 'https://img.demo/ssd-2t.jpg', 'PCIe NVMe solid state drive, high capacity', 189.00),
('1010', 'HDD 4TB', 'https://img.demo/hdd-4t.jpg', 'Mechanical storage for archive', 89.00),
('1011', 'HDD 8TB', 'https://img.demo/hdd-8t.jpg', 'Mechanical storage for large media archive', 169.00),
('1012', 'Case Nero', 'https://img.demo/case-black.jpg', 'ATX mid tower black', 69.00),
('1013', 'Case Bianco', 'https://img.demo/case-white.jpg', 'ATX mid tower white', 79.00),
('1014', 'PSU 650W', 'https://img.demo/psu-650.jpg', '80+ Gold 650W', 79.00),
('1015', 'PSU 850W', 'https://img.demo/psu-850.jpg', '80+ Gold 850W', 129.00),
('1016', 'Air Cooler', 'https://img.demo/cool-air.jpg', 'Tower air cooler', 39.00),
('1017', 'AIO 240mm', 'https://img.demo/cool-aio.jpg', 'Liquid cooler 240mm', 119.00),
('1018', 'Laptop CPU U5', 'https://img.demo/lcpu-u5.jpg', 'Mobile CPU for office notebooks', 219.00),
('1019', 'Laptop CPU U7', 'https://img.demo/lcpu-u7.jpg', 'Mobile CPU for premium notebooks', 349.00),
('1020', 'Laptop RAM 16GB', 'https://img.demo/lram-16.jpg', 'LPDDR5 memory package', 99.00),
('1021', 'Laptop RAM 32GB', 'https://img.demo/lram-32.jpg', 'LPDDR5 memory package, creator tier', 179.00),
('1022', 'Laptop SSD 512GB', 'https://img.demo/lssd-512.jpg', 'Single-sided notebook SSD', 79.00),
('1023', 'Laptop SSD 1TB', 'https://img.demo/lssd-1t.jpg', 'Single-sided notebook SSD high capacity', 149.00),
('1024', 'Display FHD 14', 'https://img.demo/ldisp-fhd.jpg', '14 inch FHD matte display', 159.00),
('1025', 'Display OLED 14', 'https://img.demo/ldisp-oled.jpg', '14 inch OLED wide gamut display', 299.00),
('1026', 'Server CPU 4310', 'https://img.demo/scpu-4310.jpg', 'Server CPU for entry virtualization', 359.00),
('1027', 'Server CPU 5410', 'https://img.demo/scpu-5410.jpg', 'Server CPU for denser workloads', 549.00),
('1028', 'RAM ECC 32GB', 'https://img.demo/sram-32.jpg', 'ECC RDIMM module', 229.00),
('1029', 'RAM ECC 64GB', 'https://img.demo/sram-64.jpg', 'ECC RDIMM module high capacity', 419.00),
('1030', 'Storage RAID 4TB', 'https://img.demo/sraid-4.jpg', 'RAID set for entry server', 279.00),
('1031', 'Storage RAID 8TB', 'https://img.demo/sraid-8.jpg', 'RAID set for larger server datasets', 499.00),
('1032', 'Scheda rete 10GbE', 'https://img.demo/snic-10g.jpg', 'Dual port 10GbE network card', 99.00),
('1033', 'Scheda rete 25GbE', 'https://img.demo/snic-25g.jpg', 'Dual port 25GbE network card', 189.00),
('1034', 'Volume stampa 220mm', 'https://img.demo/p3d-vol-220.jpg', 'Build volume 220x220x250', 149.00),
('1035', 'Volume stampa 300mm', 'https://img.demo/p3d-vol-300.jpg', 'Build volume 300x300x350', 279.00),
('1036', 'Ugello 0.4mm', 'https://img.demo/p3d-noz-04.jpg', 'Nozzle for detail printing', 19.00),
('1037', 'Ugello 0.6mm', 'https://img.demo/p3d-noz-06.jpg', 'Nozzle for faster printing', 29.00),
('1038', 'Camera 4K', 'https://img.demo/dr-cam-4k.jpg', 'Stabilized camera 4K', 229.00),
('1039', 'Camera 8K', 'https://img.demo/dr-cam-8k.jpg', 'Stabilized camera 8K', 429.00),
('1040', 'Batteria 30 min', 'https://img.demo/dr-bat-30.jpg', 'Flight battery standard endurance', 79.00),
('1041', 'Batteria 45 min', 'https://img.demo/dr-bat-45.jpg', 'Flight battery long endurance', 129.00),
('1042', 'Amplificatore 100W', 'https://img.demo/au-amp-100.jpg', 'Stereo amplifier 100W', 199.00),
('1043', 'Amplificatore 200W', 'https://img.demo/au-amp-200.jpg', 'Stereo amplifier 200W', 349.00),
('1044', 'Coppia casse 2 vie', 'https://img.demo/au-spk-2.jpg', 'Bookshelf speaker pair', 249.00),
('1045', 'Coppia casse 4 vie', 'https://img.demo/au-spk-4.jpg', 'Floorstanding speaker pair', 449.00),
('1046', 'SoC Mobile M', 'https://img.demo/sp-soc-m.jpg', 'Smartphone SoC mid tier', 189.00),
('1047', 'SoC Mobile X', 'https://img.demo/sp-soc-x.jpg', 'Smartphone SoC high tier', 329.00),
('1048', 'RAM 8GB mobile', 'https://img.demo/sp-ram-8.jpg', 'LPDDR mobile memory', 69.00),
('1049', 'RAM 12GB mobile', 'https://img.demo/sp-ram-12.jpg', 'LPDDR mobile memory high capacity', 119.00),
('1050', 'Storage 128GB', 'https://img.demo/sp-sto-128.jpg', 'UFS mobile storage', 79.00),
('1051', 'Storage 256GB', 'https://img.demo/sp-sto-256.jpg', 'UFS mobile storage high capacity', 139.00),
('1052', 'NAS CPU N100', 'https://img.demo/nascpu-n100.jpg', 'Low power CPU for home NAS', 119.00),
('1053', 'NAS CPU i3', 'https://img.demo/nascpu-i3.jpg', 'Higher performance CPU for home NAS', 219.00),
('1054', 'NAS RAM 8GB', 'https://img.demo/nasram-8.jpg', 'Memory module for NAS', 49.00),
('1055', 'NAS RAM 16GB', 'https://img.demo/nasram-16.jpg', 'Memory module for NAS high capacity', 89.00),
('1056', 'NAS Disk 4TB', 'https://img.demo/nasdisk-4.jpg', 'CMR disk for RAID', 119.00),
('1057', 'NAS Disk 8TB', 'https://img.demo/nasdisk-8.jpg', 'CMR disk high capacity for RAID', 209.00);

INSERT INTO product(code, name, type, description, min_price, max_price) VALUES
('2001', 'PC Desktop Gaming', 'COMPOSITE', 'Configuratore desktop gaming completo', 1012.00, 1792.00),
('2002', 'Sistema elaborazione', 'COMPOSITE', 'Sottosistema CPU RAM GPU', 637.00, 1077.00),
('2003', 'Bundle scheda madre', 'COMPOSITE', 'Piattaforma CPU e RAM', 318.00, 488.00),
('2004', 'Sistema archiviazione', 'COMPOSITE', 'Storage primario e secondario', 188.00, 358.00),
('2005', 'CPU', 'SIMPLE', 'Processore desktop', 229.00, 329.00),
('2006', 'RAM', 'SIMPLE', 'Memoria desktop DDR5', 89.00, 159.00),
('2007', 'GPU', 'SIMPLE', 'Scheda grafica desktop', 319.00, 589.00),
('2008', 'SSD principale', 'SIMPLE', 'Unita SSD sistema', 99.00, 189.00),
('2009', 'HDD secondario', 'SIMPLE', 'Unita HDD archivio', 89.00, 169.00),
('2010', 'Case', 'SIMPLE', 'Case desktop ATX', 69.00, 79.00),
('2011', 'Alimentatore', 'SIMPLE', 'Power supply desktop', 79.00, 129.00),
('2012', 'Raffreddamento', 'SIMPLE', 'Sistema di raffreddamento CPU', 39.00, 119.00),
('2013', 'Laptop Ufficio', 'COMPOSITE', 'Notebook per uso ufficio e studio', 556.00, 976.00),
('2014', 'CPU laptop', 'SIMPLE', 'Processore notebook', 219.00, 349.00),
('2015', 'RAM laptop', 'SIMPLE', 'Memoria notebook', 99.00, 179.00),
('2016', 'SSD laptop', 'SIMPLE', 'Storage notebook', 79.00, 149.00),
('2017', 'Display laptop', 'SIMPLE', 'Schermo notebook', 159.00, 299.00),
('2018', 'Server Aziendale', 'COMPOSITE', 'Server base per servizi aziendali', 966.00, 1656.00),
('2019', 'CPU server', 'SIMPLE', 'Processore server', 359.00, 549.00),
('2020', 'RAM ECC', 'SIMPLE', 'Memoria ECC server', 229.00, 419.00),
('2021', 'Storage RAID', 'SIMPLE', 'Storage RAID server', 279.00, 499.00),
('2022', 'Scheda rete', 'SIMPLE', 'Network adapter server', 99.00, 189.00),
('2023', 'PC Desktop Ufficio', 'COMPOSITE', 'Desktop per ufficio e produttivita', 417.00, 587.00),
('2024', 'CPU ufficio', 'SIMPLE', 'Processore per PC ufficio', 229.00, 239.00),
('2025', 'RAM ufficio', 'SIMPLE', 'Memoria per PC ufficio', 89.00, 159.00),
('2026', 'Storage ufficio', 'SIMPLE', 'SSD per PC ufficio', 99.00, 189.00),
('2027', 'Laptop Base', 'COMPOSITE', 'Notebook entry level', 397.00, 677.00),
('2028', 'CPU laptop base', 'SIMPLE', 'CPU per laptop base', 219.00, 349.00),
('2029', 'RAM laptop base', 'SIMPLE', 'RAM per laptop base', 99.00, 99.00),
('2030', 'Storage laptop base', 'SIMPLE', 'Storage per laptop base', 79.00, 229.00),
('2031', 'Laptop Pro', 'COMPOSITE', 'Notebook professionale', 467.00, 827.00),
('2032', 'CPU laptop pro', 'SIMPLE', 'CPU per laptop pro', 219.00, 349.00),
('2033', 'RAM laptop pro', 'SIMPLE', 'RAM per laptop pro', 99.00, 179.00),
('2034', 'Storage laptop pro', 'SIMPLE', 'Storage per laptop pro', 149.00, 299.00),
('2035', 'Workstation Grafica', 'COMPOSITE', 'Workstation per grafica e rendering', 807.00, 1177.00),
('2036', 'CPU workstation', 'SIMPLE', 'CPU per workstation', 329.00, 359.00),
('2037', 'GPU workstation', 'SIMPLE', 'GPU per workstation', 319.00, 589.00),
('2038', 'RAM workstation', 'SIMPLE', 'RAM per workstation', 159.00, 229.00),
('2039', 'Stampante 3D', 'COMPOSITE', 'Configuratore stampante 3D', 168.00, 308.00),
('2040', 'Volume stampa', 'SIMPLE', 'Volume massimo di stampa', 149.00, 279.00),
('2041', 'Ugello', 'SIMPLE', 'Diametro ugello', 19.00, 29.00),
('2042', 'Drone Pro', 'COMPOSITE', 'Configuratore drone professionale', 308.00, 558.00),
('2043', 'Camera drone', 'SIMPLE', 'Camera integrata drone', 229.00, 429.00),
('2044', 'Batteria drone', 'SIMPLE', 'Autonomia di volo', 79.00, 129.00),
('2045', 'Impianto Audio', 'COMPOSITE', 'Configuratore impianto stereo', 448.00, 798.00),
('2046', 'Amplificatore', 'SIMPLE', 'Amplificatore stereo', 199.00, 349.00),
('2047', 'Diffusori', 'SIMPLE', 'Coppia casse', 249.00, 449.00),
('2048', 'Smartphone Configurabile', 'COMPOSITE', 'Configuratore smartphone', 337.00, 587.00),
('2049', 'SoC smartphone', 'SIMPLE', 'System on chip mobile', 189.00, 329.00),
('2050', 'RAM smartphone', 'SIMPLE', 'Memoria RAM smartphone', 69.00, 119.00),
('2051', 'Storage smartphone', 'SIMPLE', 'Storage smartphone', 79.00, 139.00),
('2052', 'NAS Domestico', 'COMPOSITE', 'Configuratore NAS per uso domestico', 287.00, 517.00),
('2053', 'CPU NAS', 'SIMPLE', 'Processore per NAS', 119.00, 219.00),
('2054', 'RAM NAS', 'SIMPLE', 'RAM per NAS', 49.00, 89.00),
('2055', 'Dischi NAS', 'SIMPLE', 'Dischi per NAS', 119.00, 209.00);

INSERT INTO product_sku(product_code, sku_code) VALUES
('2005', '1001'), ('2005', '1002'), ('2005', '1003'),
('2006', '1004'), ('2006', '1005'),
('2007', '1006'), ('2007', '1007'),
('2008', '1008'), ('2008', '1009'),
('2009', '1010'), ('2009', '1011'),
('2010', '1012'), ('2010', '1013'),
('2011', '1014'), ('2011', '1015'),
('2012', '1016'), ('2012', '1017'),
('2014', '1018'), ('2014', '1019'),
('2015', '1020'), ('2015', '1021'),
('2016', '1022'), ('2016', '1023'),
('2017', '1024'), ('2017', '1025'),
('2019', '1026'), ('2019', '1027'),
('2020', '1028'), ('2020', '1029'),
('2021', '1030'), ('2021', '1031'),
('2022', '1032'), ('2022', '1033'),
('2024', '1001'), ('2024', '1002'),
('2025', '1004'), ('2025', '1005'),
('2026', '1008'), ('2026', '1009'),
('2028', '1018'), ('2028', '1019'),
('2029', '1020'),
('2030', '1022'), ('2030', '1023'),
('2032', '1018'), ('2032', '1019'),
('2033', '1020'), ('2033', '1021'),
('2034', '1023'), ('2034', '1009'),
('2036', '1003'), ('2036', '1026'),
('2037', '1006'), ('2037', '1007'),
('2038', '1005'), ('2038', '1028'),
('2040', '1034'), ('2040', '1035'),
('2041', '1036'), ('2041', '1037'),
('2043', '1038'), ('2043', '1039'),
('2044', '1040'), ('2044', '1041'),
('2046', '1042'), ('2046', '1043'),
('2047', '1044'), ('2047', '1045'),
('2049', '1046'), ('2049', '1047'),
('2050', '1048'), ('2050', '1049'),
('2051', '1050'), ('2051', '1051'),
('2053', '1052'), ('2053', '1053'),
('2054', '1054'), ('2054', '1055'),
('2055', '1056'), ('2055', '1057');

INSERT INTO product_child(parent_product_code, child_product_code) VALUES
('2001', '2002'),
('2001', '2004'),
('2001', '2010'),
('2001', '2011'),
('2001', '2012'),
('2002', '2003'),
('2002', '2007'),
('2003', '2005'),
('2003', '2006'),
('2004', '2008'),
('2004', '2009'),
('2013', '2014'),
('2013', '2015'),
('2013', '2016'),
('2013', '2017'),
('2018', '2019'),
('2018', '2020'),
('2018', '2021'),
('2018', '2022'),
('2023', '2024'),
('2023', '2025'),
('2023', '2026'),
('2027', '2028'),
('2027', '2029'),
('2027', '2030'),
('2031', '2032'),
('2031', '2033'),
('2031', '2034'),
('2035', '2036'),
('2035', '2037'),
('2035', '2038'),
('2039', '2040'),
('2039', '2041'),
('2042', '2043'),
('2042', '2044'),
('2045', '2046'),
('2045', '2047'),
('2048', '2049'),
('2048', '2050'),
('2048', '2051'),
('2052', '2053'),
('2052', '2054'),
('2052', '2055');

INSERT INTO configuration(client_user_id, name, root_product_code) VALUES
((SELECT id FROM app_user WHERE username = 'client'), 'PC gaming economico', '2001'),
((SELECT id FROM app_user WHERE username = 'client'), 'PC gaming premium', '2001'),
((SELECT id FROM app_user WHERE username = 'client2'), 'Configurazione ufficio', '2023'),
((SELECT id FROM app_user WHERE username = 'client2'), 'Server base', '2018');

INSERT INTO configuration_item(configuration_id, simple_product_code, selected_sku_code, selected_price) VALUES
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2005', '1001', 229.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2006', '1004', 89.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2007', '1006', 319.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2008', '1008', 99.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2009', '1010', 89.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2010', '1012', 69.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2011', '1014', 79.00),
((SELECT id FROM configuration WHERE name = 'PC gaming economico'), '2012', '1016', 39.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2005', '1003', 329.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2006', '1005', 159.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2007', '1007', 589.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2008', '1009', 189.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2009', '1011', 169.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2010', '1013', 79.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2011', '1015', 129.00),
((SELECT id FROM configuration WHERE name = 'PC gaming premium'), '2012', '1017', 119.00),
((SELECT id FROM configuration WHERE name = 'Configurazione ufficio'), '2024', '1001', 229.00),
((SELECT id FROM configuration WHERE name = 'Configurazione ufficio'), '2025', '1004', 89.00),
((SELECT id FROM configuration WHERE name = 'Configurazione ufficio'), '2026', '1008', 99.00),
((SELECT id FROM configuration WHERE name = 'Server base'), '2019', '1026', 359.00),
((SELECT id FROM configuration WHERE name = 'Server base'), '2020', '1028', 229.00),
((SELECT id FROM configuration WHERE name = 'Server base'), '2021', '1030', 279.00),
((SELECT id FROM configuration WHERE name = 'Server base'), '2022', '1032', 99.00);
