-- =====================================================================
-- MivoraShop Migration V3: Expanded Categories & Multi-Category Products
-- NON-DESTRUCTIVE: Uses INSERT IGNORE only. Preserves ALL existing data.
-- =====================================================================

USE mivorashop_db;

-- 1. Add ALL expanded categories across the 7 collections (plus existing Kitchen & Living)
INSERT IGNORE INTO categories (name, description, icon, parent_category, active) VALUES
-- Women's Fashion
('Sarees', 'Silk, cotton, Banarasi and festive sarees', 'sparkles', 'Women''s Fashion', 1),
('Kurtis', 'Everyday cotton, rayon and chikankari kurtis', 'heart', 'Women''s Fashion', 1),
('Chudidars', 'Stitched and unstitched chudidar sets with dupatta', 'sparkles', 'Women''s Fashion', 1),
('Salwar Suits', 'Traditional and festive salwar suit ensembles', 'crown', 'Women''s Fashion', 1),
('Jeans', 'High-rise, straight-fit and stretch denim jeans', 'tag', 'Women''s Fashion', 1),
('Shirts', 'Crisp cotton, linen and office-ready shirts', 'tag', 'Women''s Fashion', 1),
('T-Shirts', 'Soft breathable casual and graphic t-shirts', 'tag', 'Women''s Fashion', 1),
('Tops', 'Peplum, wrap, embroidered and everyday tops', 'sparkles', 'Women''s Fashion', 1),
('Dresses', 'Midi, A-line, wrap and evening dresses', 'heart', 'Women''s Fashion', 1),
('Leggings', 'Stretch ankle-length and churidar leggings', 'tag', 'Women''s Fashion', 1),

-- Men's Fashion
('Men''s Shirts', 'Slim-fit formal, casual and linen shirts for men', 'tag', 'Men''s Fashion', 1),
('Men''s T-Shirts', 'Polo, crew-neck and athletic t-shirts for men', 'tag', 'Men''s Fashion', 1),
('Men''s Jeans', 'Classic indigo and stretch denim jeans for men', 'tag', 'Men''s Fashion', 1),
('Trousers', 'Tailored chinos, cotton and formal trousers', 'tag', 'Men''s Fashion', 1),
('Traditional Wear', 'Festive kurtas, dhoti sets and ethnic wear', 'crown', 'Men''s Fashion', 1),
('Men''s Accessories', 'Belts, ties, cufflinks and grooming kits', 'briefcase', 'Men''s Fashion', 1),

-- Footwear
('Women''s Shoes', 'Lightweight slip-ons, loafers and daily shoes', 'shoe', 'Footwear', 1),
('Men''s Shoes', 'Formal derby, oxford and casual walking shoes', 'shoe', 'Footwear', 1),
('Girls'' Footwear', 'Comfortable bellies, flats and festive footwear', 'shoe', 'Footwear', 1),
('Sandals', 'Braided, cushioned and strappy everyday sandals', 'shoe', 'Footwear', 1),
('Slippers', 'Soft home slippers and memory-foam slides', 'shoe', 'Footwear', 1),
('Sneakers', 'Breathable sporty and street-style sneakers', 'shoe', 'Footwear', 1),
('Heels', 'Block heels, wedges and evening stilettos', 'shoe', 'Footwear', 1),

-- Watches
('Women''s Watches', 'Minimalist analog and bracelet watches for women', 'watch', 'Watches', 1),
('Men''s Watches', 'Classic chronograph and leather-strap watches', 'watch', 'Watches', 1),
('Smart Watches', 'Fitness tracking and Bluetooth smart watches', 'watch', 'Watches', 1),
('Traditional Watches', 'Antique gold and ethnic festive wristwatches', 'watch', 'Watches', 1),

-- Jewellery and Accessories (Earrings, Bangles, Bracelets, Rings, Necklaces, Hair Accessories already exist)
('Chains', 'Layered box-link, snake and gold-plated chains', 'link', 'Jewellery and Accessories', 1),
('Anklets', 'Oxidized silver, beaded and ghungroo payal sets', 'link', 'Jewellery and Accessories', 1),
('Handbags', 'Tote bags, sling bags and structured clutches', 'bag', 'Jewellery and Accessories', 1),
('Wallets', 'Slim leather bifold and card-holder wallets', 'bag', 'Jewellery and Accessories', 1),
('Sunglasses', 'UV-protected aviator, cat-eye and retro shades', 'sun', 'Jewellery and Accessories', 1),

-- Home and Crafts
('Home Decor', 'Ceramic accents, tabletop sculptures and vases', 'home', 'Home and Crafts', 1),
('Handmade Crafts', 'Artisan terracotta, bamboo and painted crafts', 'sparkles', 'Home and Crafts', 1),
('Wall Hangings', 'Macrame, wooden plaques and woven wall decor', 'home', 'Home and Crafts', 1),
('Decorative Items', 'Festive urli bowls, showpieces and centrepieces', 'sparkles', 'Home and Crafts', 1),
('Lamps', 'Table lamps, lanterns and warm bedside lighting', 'sun', 'Home and Crafts', 1),
('Gift Items', 'Curated royal gift hampers and keepsake boxes', 'gift', 'Home and Crafts', 1),
('Buddha Decor', 'Zen garden Buddha sets and peaceful accents', 'lotus', 'Home and Crafts', 1),
('Handmade Art', 'Hand-painted canvas art and framed illustrations', 'sparkles', 'Home and Crafts', 1),

-- Devotional Collection
('Buddha Statues', 'Meditating, Abhaya and serene Buddha statues', 'lotus', 'Devotional Collection', 1),
('Buddha Decorative Idols', 'Resin and brass decorative Buddha idols', 'lotus', 'Devotional Collection', 1),
('Lord Murugan Idols', 'Brass and antique finish Lord Murugan idols', 'lotus', 'Devotional Collection', 1),
('Lord Shiva Statues', 'Adiyogi, Nataraja and meditating Shiva statues', 'lotus', 'Devotional Collection', 1),
('Spiritual Home Decor', 'Om wall plaques, torans and sacred accents', 'lotus', 'Devotional Collection', 1),
('Pooja Accessories', 'Brass diyas, incense holders, bells and thalis', 'lotus', 'Devotional Collection', 1),
('Devotional Gift Items', 'Blessed spiritual gift boxes and festive idols', 'gift', 'Devotional Collection', 1);

-- 2. Add 50 new diverse products across ALL new categories (uses existing approved sellers)
SET @s_jewels  = (SELECT id FROM sellers WHERE approval_status = 'APPROVED' ORDER BY id ASC LIMIT 1);
SET @s_kitchen = (SELECT id FROM sellers WHERE approval_status = 'APPROVED' ORDER BY id ASC LIMIT 1 OFFSET 1);
SET @s_home    = (SELECT id FROM sellers WHERE approval_status = 'APPROVED' ORDER BY id ASC LIMIT 1 OFFSET 2);
SET @s_kitchen = COALESCE(@s_kitchen, @s_jewels);
SET @s_home    = COALESCE(@s_home, @s_jewels);

INSERT IGNORE INTO products
(seller_id, category_id, name, sku, brand, description, price, discounted_price, original_price, stock, sizes, colors, image_url, status) VALUES
-- Women's Fashion
(@s_jewels, (SELECT id FROM categories WHERE name='Sarees'), 'Royal Kanchipuram Art Silk Saree', 'MIV-SAR-101', 'Mivora Weaves', 'Lustrous royal blue zari-border silk saree with matching unstitched blouse piece for weddings and festivals.', 1899.00, 1499.00, 2499.00, 22, 'Free Size (5.5m + 0.8m)', 'Royal Blue, Navy, Peacock', '/images/products/c01.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Sarees'), 'Banarasi Sky Blue Tissue Saree', 'MIV-SAR-102', 'Mivora Weaves', 'Featherlight woven Banarasi saree in serene sky blue with silver floral motifs.', 1699.00, 1299.00, 2299.00, 18, 'Free Size', 'Sky Blue, Silver, Ice Blue', '/images/products/c02.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Kurtis'), 'Chikankari Embroidered Cotton Kurti', 'MIV-KRT-101', 'Aanya Ethnic', 'Breathable pure cotton straight kurti with delicate white Lucknowi embroidery.', 799.00, 649.00, 1199.00, 40, 'S, M, L, XL, XXL', 'Royal Blue, White, Sky Blue', '/images/products/c03.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Kurtis'), 'Navy Printed A-Line Rayon Kurti', 'MIV-KRT-102', 'Aanya Ethnic', 'Flowy everyday rayon kurti featuring minimal foil prints and side pocket.', 699.00, 549.00, 999.00, 45, 'S, M, L, XL', 'Navy Blue, Teal', '/images/products/c04.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Chudidars'), 'Floral Cotton Chudidar Material Set', 'MIV-CHU-101', 'Kala Loom', 'Soft breathable 3-piece chudidar set with printed chiffon dupatta.', 999.00, 799.00, 1499.00, 30, 'Free Size (Unstitched)', 'Ice Blue, Navy, White', '/images/products/c05.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Salwar Suits'), 'Festive Zari Border Salwar Suit', 'MIV-SLW-101', 'Kala Loom', 'Ready-to-wear silk-blend salwar suit paired with scalloped organza dupatta.', 1499.00, 1199.00, 1999.00, 24, 'S, M, L, XL', 'Royal Blue, Turkish Blue', '/images/products/c06.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Jeans'), 'High-Rise Stretch Indigo Jeans', 'MIV-JNS-101', 'BlueThread', 'Classic tapered ankle-length stretch denim built for all-day comfort.', 1199.00, 899.00, 1699.00, 36, '26, 28, 30, 32, 34', 'Dark Indigo, Mid Blue', '/images/products/c07.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Shirts'), 'Crisp Sky Cotton Oxford Shirt', 'MIV-SHR-101', 'BlueThread', 'Tailored regular-fit button-down shirt suited for office and smart casual styling.', 849.00, 699.00, 1299.00, 32, 'S, M, L, XL', 'Sky Blue, White, Navy', '/images/products/c08.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='T-Shirts'), 'Combed Cotton Relaxed Graphic Tee', 'MIV-TSH-101', 'UrbanWave', 'Ultra-soft bio-washed cotton t-shirt with minimalist royal crest print.', 499.00, 399.00, 699.00, 50, 'XS, S, M, L, XL', 'Navy, Ice Blue, White', '/images/products/c09.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Tops'), 'Ruffled Azure Peplum Casual Top', 'MIV-TOP-101', 'Aanya Ethnic', 'Flattering smocked-waist georgette top with subtle puff sleeves.', 599.00, 479.00, 899.00, 38, 'S, M, L, XL', 'Azure Blue, White', '/images/products/c10.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Dresses'), 'Royal Pleated Wrap Midi Dress', 'MIV-DRS-101', 'Veloura Studio', 'Elegant crepe wrap dress with tie belt ideal for brunches and celebrations.', 1299.00, 999.00, 1899.00, 26, 'S, M, L, XL', 'Royal Blue, Navy Blue', '/images/products/c11.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Leggings'), '4-Way Stretch Ankle Leggings', 'MIV-LEG-101', 'Aanya Ethnic', 'Combed cotton-lycra soft leggings with wide anti-roll waistband.', 399.00, 299.00, 599.00, 60, 'S, M, L, XL, XXL', 'Navy Blue, Black, Royal Blue', '/images/products/c12.svg', 'ACTIVE'),

-- Men's Fashion
(@s_jewels, (SELECT id FROM categories WHERE name='Men''s Shirts'), 'Slim-Fit Navy Formal Cotton Shirt', 'MIV-MSH-101', 'AzureMen', 'Wrinkle-resistant satin-weave dress shirt with structured spread collar.', 999.00, 799.00, 1499.00, 40, '38, 40, 42, 44', 'Navy Blue, Sky Blue, White', '/images/products/c13.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Men''s Shirts'), 'Checked Breathable Linen Blend Shirt', 'MIV-MSH-102', 'AzureMen', 'Relaxed weekend linen-cotton shirt with rolled sleeve tab detail.', 1099.00, 849.00, 1599.00, 30, 'M, L, XL, XXL', 'Blue Check, Ice Check', '/images/products/c14.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Men''s T-Shirts'), 'Classic Navy Pique Polo T-Shirt', 'MIV-MTS-101', 'UrbanWave', 'Breathable honeycomb cotton polo with tipped collar and cuffs.', 699.00, 549.00, 999.00, 48, 'S, M, L, XL, XXL', 'Navy Blue, Royal Blue, Teal', '/images/products/c15.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Men''s Jeans'), 'Mid-Wash Slim Stretch Denim Jeans', 'MIV-MJN-101', 'BlueThread', 'Durable cotton-elastane 5-pocket jeans engineered for flexible everyday movement.', 1399.00, 1099.00, 1999.00, 34, '30, 32, 34, 36, 38', 'Indigo, Ice Blue', '/images/products/c16.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Trousers'), 'Tailored Navy Chino Trousers', 'MIV-TRS-101', 'AzureMen', 'Versatile flat-front cotton twill chinos suitable for meetings or evenings.', 1199.00, 949.00, 1799.00, 30, '30, 32, 34, 36', 'Navy, Slate Blue, Khaki', '/images/products/c17.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Traditional Wear'), 'Festive Royal Blue Silk Kurta', 'MIV-TRD-101', 'Kala Loom', 'Mandarin-collar jacquard kurta crafted for weddings, Diwali and celebrations.', 1399.00, 1099.00, 1999.00, 22, 'S, M, L, XL, XXL', 'Royal Blue, Cream, Teal', '/images/products/c18.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Men''s Accessories'), 'Reversible Leather Belt & Tie Gift Set', 'MIV-MAC-101', 'AzureMen', 'Matched satin silk navy tie and genuine-look leather belt in presentation box.', 899.00, 699.00, 1299.00, 35, 'Free Size', 'Navy / Black', '/images/products/c19.svg', 'ACTIVE'),

-- Footwear
(@s_kitchen, (SELECT id FROM categories WHERE name='Women''s Shoes'), 'Comfort Knit Slip-On Walking Shoes', 'MIV-WSH-101', 'StepAzure', 'Ultra-lightweight breathable mesh slip-on shoes with cushioned arch support.', 999.00, 799.00, 1499.00, 30, 'UK 4, 5, 6, 7, 8', 'Sky Blue, Navy, White', '/images/products/c20.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Men''s Shoes'), 'Classic Formal Leather-Look Derby Shoes', 'MIV-MSW-101', 'StepAzure', 'Polished cushioned office derby shoes with slip-resistant TPR outsole.', 1499.00, 1199.00, 2199.00, 25, 'UK 7, 8, 9, 10', 'Black, Dark Tan', '/images/products/c21.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Girls'' Footwear'), 'Sparkle Strap Party Flat Bellies', 'MIV-GFW-101', 'StepAzure', 'Soft padded metallic-blue strap flats ideal for birthdays and festive outings.', 649.00, 499.00, 899.00, 34, 'UK 1, 2, 3, 4, 5', 'Sky Blue, Silver', '/images/products/c22.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Sandals'), 'Braided Cushioned Flat Sandals', 'MIV-SND-101', 'StepAzure', 'Minimalist braided strap sandals with soft memory-foam footbed.', 599.00, 449.00, 899.00, 42, 'UK 4, 5, 6, 7, 8', 'Navy Blue, Beige', '/images/products/c23.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Slippers'), 'Cloud Soft Memory Foam Slides', 'MIV-SLP-101', 'StepAzure', 'Waterproof anti-skid indoor and outdoor comfort slides.', 399.00, 299.00, 599.00, 55, 'UK 5, 6, 7, 8, 9, 10', 'Ice Blue, Navy', '/images/products/c24.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Sneakers'), 'Urban Cloud White & Blue Sneakers', 'MIV-SNK-101', 'StepAzure', 'Everyday low-top lace-up sneakers accented with royal blue heel tabs.', 1399.00, 1099.00, 1999.00, 28, 'UK 6, 7, 8, 9, 10', 'White / Royal Blue', '/images/products/c25.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Heels'), 'Royal Suede Block Heel Sandals', 'MIV-HEL-101', 'Veloura Studio', 'Stable 2.5-inch ankle-strap block heels designed for effortless poise.', 1099.00, 849.00, 1599.00, 24, 'UK 4, 5, 6, 7, 8', 'Royal Blue, Navy', '/images/products/c26.svg', 'ACTIVE'),

-- Watches
(@s_kitchen, (SELECT id FROM categories WHERE name='Women''s Watches'), 'Minimalist Rose-Blue Analog Watch', 'MIV-WWC-101', 'ChronoBlu', 'Slender stainless-steel strap wristwatch featuring a shimmering sunburst dial.', 1299.00, 999.00, 1999.00, 26, 'Standard', 'Rose / Navy, Silver / Sky', '/images/products/c27.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Men''s Watches'), 'Sapphire Chronograph Leather Watch', 'MIV-MWC-101', 'ChronoBlu', 'Precision quartz chronograph watch with deep navy dial and water resistance.', 1699.00, 1349.00, 2499.00, 20, 'Standard', 'Navy / Brown, Black', '/images/products/c28.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Smart Watches'), 'PulseFit Pro Bluetooth Smart Watch', 'MIV-SWC-101', 'ChronoBlu', 'AMOLED touch display, heart-rate & SpO2 tracking, 7-day battery, IP68 rating.', 1999.00, 1599.00, 2999.00, 18, 'Standard (44mm)', 'Midnight Navy, Sky Blue', '/images/products/c29.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Traditional Watches'), 'Antique Gold Bangle Bracelet Watch', 'MIV-TWC-101', 'ChronoBlu', 'Ornate heritage bangle-style wristwatch paired seamlessly with silk sarees.', 1199.00, 899.00, 1699.00, 22, 'Standard', 'Antique Gold / Blue', '/images/products/c30.svg', 'ACTIVE'),

-- Expanded Jewellery & Accessories
(@s_jewels, (SELECT id FROM categories WHERE name='Chains'), 'Layered Gold-Plated Box Link Chain', 'MIV-CHN-101', 'Royal Aura', 'Anti-tarnish delicate box-link chain crafted for solo wear or pendants.', 399.00, 299.00, 599.00, 48, '18 inch', 'Gold, Silver', '/images/products/c31.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Anklets'), 'Oxidized Silver Ghungroo Payal Pair', 'MIV-ANK-101', 'KalaCraft', 'Traditional adjustable ankle chains finished with soft-toned miniature bells.', 349.00, 269.00, 499.00, 45, '10.5 inch (Pair)', 'Oxidized Silver', '/images/products/c32.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Handbags'), 'Structured Royal Blue Tote Handbag', 'MIV-HBG-101', 'Veloura Studio', 'Spacious vegan-leather office tote with inner zip pouch and gold hardware.', 1299.00, 999.00, 1899.00, 28, 'Medium (34x26cm)', 'Royal Blue, Navy, Tan', '/images/products/c33.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Wallets'), 'Slim RFID Navy Leather Bifold Wallet', 'MIV-WLT-101', 'AzureMen', 'Compact 8-slot card and cash wallet crafted from soft textured vegan leather.', 499.00, 399.00, 799.00, 45, 'Standard', 'Navy Blue, Black', '/images/products/c34.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Sunglasses'), 'Polarized UV400 Aviator Sunglasses', 'MIV-SGL-101', 'UrbanWave', 'Lightweight metal-frame retro aviators blocking 100% UVA/UVB glare.', 699.00, 529.00, 1099.00, 36, 'Free Size', 'Blue Mirror, Smoke Black', '/images/products/c35.svg', 'ACTIVE'),

-- Home and Crafts
(@s_home, (SELECT id FROM categories WHERE name='Home Decor'), 'Glazed Blue Ceramic Accent Vase Pair', 'MIV-HDC-101', 'BlueHaven', 'Sculptural matte-ceramic vases elevating console tables, shelves and mantels.', 899.00, 699.00, 1299.00, 26, 'Set of 2', 'Royal Blue / White', '/images/products/c36.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Handmade Crafts'), 'Hand-Painted Terracotta Planter Pot', 'MIV-HMC-101', 'ArtisanNest', 'Eco-friendly village-artisan terracotta planter detailed with mandala blue strokes.', 549.00, 429.00, 799.00, 30, '6 inch', 'Blue & Terracotta', '/images/products/c37.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Wall Hangings'), 'Handwoven Macrame Cotton Wall Hanging', 'MIV-WLH-101', 'ArtisanNest', 'Bohemian knotted cotton tapestry on smooth driftwood rod for calm interiors.', 799.00, 649.00, 1199.00, 24, '40x65 cm', 'Ivory & Sky Blue', '/images/products/c38.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Decorative Items'), 'Hammered Metal Lotus Floating Urli', 'MIV-DEC-101', 'BlueHaven', 'Festive centrepiece bowl for floating marigold petals and tealight candles.', 749.00, 599.00, 1099.00, 28, '10 inch', 'Antique Gold / Blue', '/images/products/c39.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Lamps'), 'Ambient Moroccan Cutwork Table Lamp', 'MIV-LMP-101', 'BlueHaven', 'Warm bedside glow lamp casting intricate star patterns across bedroom walls.', 999.00, 799.00, 1499.00, 22, '28 cm Tall', 'Navy Gold, Brass', '/images/products/c40.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Gift Items'), 'Royal Celebration Keepsake Gift Hamper', 'MIV-GFT-101', 'BlueHaven', 'Curated ribbon-tied box with scented candle, ceramic mug, coaster and greeting card.', 899.00, 729.00, 1299.00, 32, 'Standard Box', 'Royal Blue Box', '/images/products/c41.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Buddha Decor'), 'Miniature Zen Garden Buddha Tabletop', 'MIV-BDC-101', 'SereneAura', 'Calming desktop sand tray with resin Buddha, pebbles, bamboo rake and tealight.', 799.00, 649.00, 1199.00, 26, '22x16 cm', 'Slate & Sky Blue', '/images/products/c42.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Handmade Art'), 'Abstract Blue Horizon Framed Canvas', 'MIV-HMA-101', 'ArtisanNest', 'Textured hand-painted acrylic canvas in navy, cerulean and gold leaf accents.', 1199.00, 949.00, 1699.00, 16, '16x20 inch', 'Royal Blue & Gold', '/images/products/c43.svg', 'ACTIVE'),

-- Devotional Collection
(@s_home, (SELECT id FROM categories WHERE name='Buddha Statues'), 'Serene Meditating Buddha Statue (9")', 'MIV-BDS-101', 'SereneAura', 'Finely sculpted Dhyana Mudra Buddha statue in smooth antique sandstone-blue finish.', 1099.00, 849.00, 1599.00, 20, '9 inch', 'Blue Sandstone, Antique Gold', '/images/products/c44.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Buddha Decorative Idols'), 'Prosperity Laughing Buddha Polyresin Idol', 'MIV-BDI-101', 'SereneAura', 'Auspicious smiling Buddha decorative idol symbolizing joy, abundance and peace.', 649.00, 499.00, 949.00, 28, '6 inch', 'Antique Brass, Ivory', '/images/products/c45.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Lord Murugan Idols'), 'Antique Brass Lord Murugan Vel Idol', 'MIV-MRG-101', 'DivineCraft', 'Hand-finished traditional Karthikeya idol crafted in heavy brass polish for home mandirs.', 1299.00, 999.00, 1899.00, 18, '7 inch', 'Antique Brass', '/images/products/c46.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Lord Shiva Statues'), 'Meditating Adiyogi Lord Shiva Statue', 'MIV-SHV-101', 'DivineCraft', 'Matte obsidian-blue sculpted Adiyogi Shiva bust ideal for pooja rooms and dashboards.', 899.00, 699.00, 1299.00, 25, '6.5 inch', 'Matte Blue, Matte Black', '/images/products/c47.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Spiritual Home Decor'), 'Engraved Brass Om Door Wall Plaque', 'MIV-SPD-101', 'DivineCraft', 'Auspicious sacred Om emblem wall hanging with subtle blue enamel highlights.', 549.00, 429.00, 799.00, 34, '8 inch', 'Brass & Royal Blue', '/images/products/c48.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Pooja Accessories'), 'Pure Brass Diya, Bell & Incense Set', 'MIV-PJA-101', 'DivineCraft', 'Complete 5-piece daily pooja kit with lotus diya, temple bell and agarbatti stand.', 799.00, 629.00, 1149.00, 30, '5-Piece Set', 'Polished Brass', '/images/products/c49.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Devotional Gift Items'), 'Sacred Festive Pooja Gift Box', 'MIV-DGF-101', 'DivineCraft', 'Velvet-lined devotional gift box containing miniature brass diya, idol and incense cones.', 999.00, 799.00, 1499.00, 24, 'Gift Box', 'Royal Blue / Gold', '/images/products/c50.svg', 'ACTIVE');

-- 3. Backfill product_images for new products (primary + secondary gallery image where relevant)
INSERT INTO product_images (product_id, image_url, sort_order)
SELECT p.id, p.image_url, 0
FROM products p
WHERE p.image_url IS NOT NULL AND p.image_url <> ''
  AND NOT EXISTS (SELECT 1 FROM product_images pi WHERE pi.product_id = p.id);
