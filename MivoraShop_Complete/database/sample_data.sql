-- =====================================================================
-- MivoraShop - Standalone Sample Data SQL Script
-- Database: mivorashop_db
-- Includes: 12 Categories, 3 Approved Sample Sellers, 60 Products (<= ₹1,000)
-- Note: On first Spring Boot startup, BootstrapConfig also seeds these
--       automatically if the products table is empty.
--       Sample seller password hashes below are placeholders; replace
--       with a BCrypt hash or let BootstrapConfig create sellers safely.
-- =====================================================================

USE mivorashop_db;

-- 1. 12 Categories
INSERT IGNORE INTO categories (name, description, icon, active) VALUES
('Earrings', 'Handcrafted jhumkas, studs, hoops and festive drop earrings', 'sparkles', 1),
('Bangles', 'Silk-thread, oxidized silver, glass and brass bangle sets', 'circle-dot', 1),
('Bracelets', 'Minimalist cuffs, charm bracelets and everyday wristwear', 'link', 1),
('Rings', 'Adjustable statement rings, solitaire bands and stackable sets', 'gem', 1),
('Necklaces', 'Layered chains, pearl pendants, chokers and ethnic necklaces', 'heart', 1),
('Hair Accessories', 'Claw clips, velvet scrunchies, pearl pins and satin headbands', 'crown', 1),
('Kitchen Utensils', 'Daily stainless steel, wooden and ceramic kitchen essentials', 'utensils', 1),
('Ladles', 'Deep soup ladles, serving karchis, oil skimmers and gravy spoons', 'soup', 1),
('Spoons', 'Dining spoons, measuring sets, spice spoons and dessert cutlery', 'spoon', 1),
('Kitchen Tools', 'Peelers, whisks, graters, mashers, tongs and prep gadgets', 'wrench', 1),
('Home Essentials', 'Coasters, trays, desk organizers, linen cloths and ambient accents', 'home', 1),
('Storage Accessories', 'Airtight jars, spice racks, wardrobe pouches and stackable boxes', 'box', 1);

-- 2. 3 Sample Approved Sellers (use BootstrapConfig or BCrypt hash for login)
INSERT IGNORE INTO users (full_name, email, phone, password_hash, role, status) VALUES
('Kavya Nair', 'jewels.partner@mivorashop.local', '9840100101', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4k4x9K8Q0uJ0z6P3K1fG1H2I3J4', 'SELLER', 'APPROVED'),
('Rohan Kulkarni', 'kitchen.partner@mivorashop.local', '9822100202', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4k4x9K8Q0uJ0z6P3K1fG1H2I3J4', 'SELLER', 'APPROVED'),
('Meera Deshmukh', 'home.partner@mivorashop.local', '9845100303', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4k4x9K8Q0uJ0z6P3K1fG1H2I3J4', 'SELLER', 'APPROVED');

INSERT IGNORE INTO sellers (user_id, shop_name, shop_address, business_details, approval_status)
SELECT id, 'Royal Aura Jewels', '14 Anna Nagar Main Road, Chennai, Tamil Nadu - 600040',
       'Curated fashion jewellery, earrings, bangles, bracelets, rings, necklaces & hair styling pieces.', 'APPROVED'
FROM users WHERE email = 'jewels.partner@mivorashop.local';

INSERT IGNORE INTO sellers (user_id, shop_name, shop_address, business_details, approval_status)
SELECT id, 'SteelCraft Kitchen Studio', '28 FC Road, Shivajinagar, Pune, Maharashtra - 411005',
       'Premium food-grade stainless steel utensils, ladles, spoons and ergonomic Indian kitchen tools.', 'APPROVED'
FROM users WHERE email = 'kitchen.partner@mivorashop.local';

INSERT IGNORE INTO sellers (user_id, shop_name, shop_address, business_details, approval_status)
SELECT id, 'BlueHaven Home Living', '72 Indiranagar 100 Feet Road, Bengaluru, Karnataka - 560038',
       'Minimalist home essentials, pantry containers, organizers and smart storage accessories.', 'APPROVED'
FROM users WHERE email = 'home.partner@mivorashop.local';

-- 3. 60 Realistic Sample Products (5 per category, ALL <= ₹1,000)
SET @s_jewels  = (SELECT id FROM sellers WHERE shop_name = 'Royal Aura Jewels' LIMIT 1);
SET @s_kitchen = (SELECT id FROM sellers WHERE shop_name = 'SteelCraft Kitchen Studio' LIMIT 1);
SET @s_home    = (SELECT id FROM sellers WHERE shop_name = 'BlueHaven Home Living' LIMIT 1);

INSERT IGNORE INTO products (seller_id, category_id, name, sku, brand, description, price, original_price, stock, image_url, status) VALUES
-- Earrings
(@s_jewels, (SELECT id FROM categories WHERE name='Earrings'), 'Kundan Pearl Dome Jhumkas', 'MIV-EAR-001', 'Royal Aura', 'Hand-finished antique gold jhumkas accented with creamy freshwater-look pearls and mirror kundan drops.', 349.00, 499.00, 45, '/images/products/p01.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Earrings'), 'Sapphire Blue Crystal Studs', 'MIV-EAR-002', 'Royal Aura', 'Lightweight royal blue faceted crystal stud earrings with hypoallergenic stainless steel posts.', 229.00, 349.00, 60, '/images/products/p02.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Earrings'), 'Oxidized Silver Lotus Hoops', 'MIV-EAR-003', 'KalaCraft', 'Artisan-carved oxidized silver-tone hoop earrings featuring delicate lotus motifs for daily wear.', 199.00, 299.00, 50, '/images/products/p03.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Earrings'), 'Minimalist Twisted Gold Hoops', 'MIV-EAR-004', 'Aurelia', 'Chunky hollow-core twisted gold-plated hoops that stay featherlight from office hours to evening dinners.', 279.00, 399.00, 40, '/images/products/p04.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Earrings'), 'Rose Quartz Teardrop Danglers', 'MIV-EAR-005', 'Veloura', 'Graceful teardrop dangle earrings set with soft quartz stones and slender plated hooks.', 399.00, 549.00, 30, '/images/products/p05.svg', 'ACTIVE'),
-- Bangles
(@s_jewels, (SELECT id FROM categories WHERE name='Bangles'), 'Royal Blue Silk Thread Bangle Set (12 pcs)', 'MIV-BAN-001', 'Royal Aura', 'Hand-wrapped silk thread bangles in navy, sky and silver zari finish — ideal for festive outfits.', 449.00, 649.00, 35, '/images/products/p06.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bangles'), 'Antique Temple Gold Kadas (Pair)', 'MIV-BAN-002', 'KalaCraft', 'Openable hinged brass kada bangles with traditional floral engraving and matte antique gold polish.', 599.00, 799.00, 25, '/images/products/p07.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bangles'), 'Oxidized Ghungroo Charm Bangles (Set of 4)', 'MIV-BAN-003', 'Banjara', 'Bohemian oxidized bangles strung with tiny melodic ghungroo bells.', 329.00, 449.00, 40, '/images/products/p08.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bangles'), 'Velvet Glass Festive Bangles (24 pcs)', 'MIV-BAN-004', 'Noorani', 'Smooth matte-velvet glass bangles in midnight blue and ice silver shades.', 269.00, 399.00, 55, '/images/products/p09.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bangles'), 'Pearl Border Bridal Chudi Set', 'MIV-BAN-005', 'Veloura', 'Refined slim bangles framed with micro-pearl clusters and rhodium-plated accent bands.', 549.00, 749.00, 20, '/images/products/p10.svg', 'ACTIVE'),
-- Bracelets
(@s_jewels, (SELECT id FROM categories WHERE name='Bracelets'), 'Evil Eye Blue Enamel Link Bracelet', 'MIV-BRC-001', 'Royal Aura', 'Dainty adjustable chain bracelet featuring a glossy royal blue enamel evil-eye charm.', 249.00, 379.00, 50, '/images/products/p11.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bracelets'), 'Hammered Rose Gold Open Cuff', 'MIV-BRC-002', 'Aurelia', 'Minimalist textured open cuff bracelet designed to stack effortlessly with wristwatches.', 349.00, 499.00, 38, '/images/products/p12.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bracelets'), 'Freshwater Pearl Stretch Bracelet', 'MIV-BRC-003', 'Veloura', 'Classic glossy pearl strand on a durable clear elastic cord for instant elegance.', 299.00, 449.00, 42, '/images/products/p13.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bracelets'), 'Sterling-Look Infinity Chain Bracelet', 'MIV-BRC-004', 'Lumea', 'Silver-plated slender bracelet centered with a sparkling cubic zirconia infinity emblem.', 219.00, 329.00, 60, '/images/products/p14.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Bracelets'), 'Celestial Star & Moon Charm Bracelet', 'MIV-BRC-005', 'Lumea', 'Playful layered wrist bracelet adorned with miniature crescent moon and navy-stone star charms.', 289.00, 399.00, 45, '/images/products/p15.svg', 'ACTIVE'),
-- Rings
(@s_jewels, (SELECT id FROM categories WHERE name='Rings'), 'Royal Sapphire Halo Adjustable Ring', 'MIV-RNG-001', 'Royal Aura', 'Deep navy oval solitaire surrounded by shimmering micro-pave crystals on an adjustable band.', 259.00, 399.00, 55, '/images/products/p16.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Rings'), 'Stackable Minimalist Gold Rings (Set of 5)', 'MIV-RNG-002', 'Aurelia', 'Curated five-piece ring set with wave, twist, signet and solitaire profiles.', 299.00, 449.00, 48, '/images/products/p17.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Rings'), 'Oxidized Silver Peacock Statement Ring', 'MIV-RNG-003', 'KalaCraft', 'Bold artisan-style adjustable cocktail ring sculpted with intricate feather textures.', 189.00, 279.00, 50, '/images/products/p18.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Rings'), 'Freshwater Pearl Open Wrap Ring', 'MIV-RNG-004', 'Veloura', 'Twin-tip open wrap ring pairing a lustrous faux pearl with a crisp crystal teardrop.', 219.00, 329.00, 40, '/images/products/p19.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Rings'), 'Blue Enamel Signet Pinky Ring', 'MIV-RNG-005', 'Lumea', 'Modern glossy enamel signet ring with smooth beveled edges and anti-tarnish coat.', 239.00, 349.00, 36, '/images/products/p20.svg', 'ACTIVE'),
-- Necklaces
(@s_jewels, (SELECT id FROM categories WHERE name='Necklaces'), 'Layered Gold Coin Medallion Necklace', 'MIV-NCK-001', 'Aurelia', 'Two-tier delicate chain necklace completed with brushed minimalist medallion pendants.', 499.00, 699.00, 32, '/images/products/p21.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Necklaces'), 'Pearl Drop Y-Chain Pendant Necklace', 'MIV-NCK-002', 'Veloura', 'Refined lariat-inspired necklace crafted with a single luminous pearl drop.', 379.00, 549.00, 44, '/images/products/p22.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Necklaces'), 'Royal Kundan Velvet Choker Set', 'MIV-NCK-003', 'Royal Aura', 'Statement bridal-inspired choker necklace inlaid with brilliant kundan stones.', 799.00, 999.00, 20, '/images/products/p23.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Necklaces'), 'Blue Teardrop Solitaire Pendant', 'MIV-NCK-004', 'Lumea', 'Delicate rhodium-finished box chain showcasing an ocean-blue pear-cut crystal pendant.', 349.00, 499.00, 46, '/images/products/p24.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Necklaces'), 'Oxidized Tribal Beaded Mala Necklace', 'MIV-NCK-005', 'KalaCraft', 'Artisanal antique silver-tone long necklace finished with woven thread tassels.', 459.00, 649.00, 28, '/images/products/p25.svg', 'ACTIVE'),
-- Hair Accessories
(@s_jewels, (SELECT id FROM categories WHERE name='Hair Accessories'), 'Matte Royal Blue Claw Clip Duo', 'MIV-HAR-001', 'Veloura', 'Strong non-slip matte jumbo hair claw clips engineered to hold thick hair all day.', 179.00, 269.00, 70, '/images/products/p26.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Hair Accessories'), 'Pure Satin Scrunchie Gift Set (6 pcs)', 'MIV-HAR-002', 'Aurelia', 'Friction-free silky satin scrunchies in navy, sky blue, ice silver and ivory.', 249.00, 349.00, 65, '/images/products/p27.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Hair Accessories'), 'Pearl Embellished Bobby Pin Set (8 pcs)', 'MIV-HAR-003', 'Royal Aura', 'Chic pearl-cluster bridal and party hair pins for buns and waves.', 199.00, 299.00, 55, '/images/products/p28.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Hair Accessories'), 'Knotted Velvet Padded Headband', 'MIV-HAR-004', 'Lumea', 'Soft cushioned navy velvet hairband with pinch-free flexible lining.', 219.00, 319.00, 50, '/images/products/p29.svg', 'ACTIVE'),
(@s_jewels, (SELECT id FROM categories WHERE name='Hair Accessories'), 'Crystal Floral Side Hair Comb', 'MIV-HAR-005', 'KalaCraft', 'Sculpted metallic floral side comb dotted with sky-tinted crystals.', 299.00, 429.00, 35, '/images/products/p30.svg', 'ACTIVE'),
-- Kitchen Utensils
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Utensils'), 'Heavy-Gauge Stainless Steel Tope (1.5L)', 'MIV-KUT-001', 'SteelCraft', 'Mirror-polished induction-friendly patila vessel ideal for boiling milk, tea and curries.', 549.00, 749.00, 30, '/images/products/p31.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Utensils'), 'Tri-Ply Tadka Pan with Cool Handle', 'MIV-KUT-002', 'SteelCraft', 'Balanced small seasoning pan built for even spice tempering.', 499.00, 679.00, 34, '/images/products/p32.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Utensils'), 'Sheesham Wood Roti Rolling Pin (Belan)', 'MIV-KUT-003', 'GraminHome', 'Smooth hand-turned solid rosewood belan crafted for effortless chapatis.', 279.00, 399.00, 48, '/images/products/p33.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Utensils'), 'Steel Mixing Bowl Trio (Nested Set)', 'MIV-KUT-004', 'SteelCraft', 'Three deep food-grade stainless steel bowls for kneading dough and salads.', 699.00, 899.00, 26, '/images/products/p34.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Utensils'), 'Ceramic Butter Dish with Bamboo Lid', 'MIV-KUT-005', 'BlueHaven', 'Minimalist stoneware butter box with silicone-sealed bamboo cover.', 429.00, 579.00, 32, '/images/products/p35.svg', 'ACTIVE'),
-- Ladles
(@s_kitchen, (SELECT id FROM categories WHERE name='Ladles'), 'Deep Stainless Steel Soup Ladle (120ml)', 'MIV-LAD-001', 'SteelCraft', 'One-piece brushed stainless steel karchi with pouring lip.', 199.00, 279.00, 60, '/images/products/p36.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Ladles'), 'Perforated Skimmer Ladle (Jhara)', 'MIV-LAD-002', 'SteelCraft', 'Wide slotted frying skimmer that drains excess oil swiftly.', 229.00, 329.00, 52, '/images/products/p37.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Ladles'), 'Heat-Safe Silicone Gravy Ladle', 'MIV-LAD-003', 'ChefLine', 'BPA-free navy silicone ladle safe for non-stick cookware up to 230°C.', 259.00, 369.00, 46, '/images/products/p38.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Ladles'), 'Long-Handle Dal Serving Ladle Set (2 pcs)', 'MIV-LAD-004', 'SteelCraft', 'Matched deep dal ladle and flat rice server in 304 stainless steel.', 349.00, 469.00, 40, '/images/products/p39.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Ladles'), 'Teak Wood Handcrafted Curry Ladle', 'MIV-LAD-005', 'GraminHome', 'Naturally oiled solid teak ladle that protects cookware coatings.', 289.00, 399.00, 35, '/images/products/p40.svg', 'ACTIVE'),
-- Spoons
(@s_kitchen, (SELECT id FROM categories WHERE name='Spoons'), 'Stainless Steel Dinner Spoon Set (12 pcs)', 'MIV-SPN-001', 'SteelCraft', 'Mirror-finish balanced dining spoons with smooth rounded edges.', 399.00, 549.00, 45, '/images/products/p41.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Spoons'), 'Color-Coded Measuring Spoon Set (6 pcs)', 'MIV-SPN-002', 'ChefLine', 'Snap-ring precision measuring spoons from 1/4 tsp to 1 tbsp.', 169.00, 249.00, 65, '/images/products/p42.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Spoons'), 'Mini Brass Masala Dabba Spoons (Set of 6)', 'MIV-SPN-003', 'GraminHome', 'Compact traditional spice spoons sized cleanly for masala tins.', 249.00, 349.00, 40, '/images/products/p43.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Spoons'), 'Long-Handle Ice Cream & Sundae Spoons (6 pcs)', 'MIV-SPN-004', 'SteelCraft', 'Slender tall-glass spoons ideal for milkshakes and desserts.', 299.00, 429.00, 38, '/images/products/p44.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Spoons'), 'Bamboo Salad & Stirring Spoon Duo', 'MIV-SPN-005', 'BlueHaven', 'Eco-friendly lightweight bamboo mixing and serving spoons.', 219.00, 319.00, 42, '/images/products/p45.svg', 'ACTIVE'),
-- Kitchen Tools
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Tools'), 'Ergonomic Y-Shape Vegetable Peeler', 'MIV-KTL-001', 'ChefLine', 'Razor-sharp dual-edge stainless steel peeler with non-slip navy grip.', 149.00, 229.00, 75, '/images/products/p46.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Tools'), 'Heavy-Duty Balloon Hand Whisk (10 inch)', 'MIV-KTL-002', 'SteelCraft', 'Stiff-wire stainless whisk designed to whip batter, curd and eggs rapidly.', 189.00, 269.00, 58, '/images/products/p47.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Tools'), '4-Sided Stainless Steel Box Grater', 'MIV-KTL-003', 'SteelCraft', 'Sturdy countertop grater with coarse, fine, ribbon and zesting blades.', 329.00, 449.00, 40, '/images/products/p48.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Tools'), 'Locking Silicone-Tip Kitchen Tongs', 'MIV-KTL-004', 'ChefLine', 'Spring-loaded steel tongs with heat-proof scalloped tips.', 269.00, 379.00, 50, '/images/products/p49.svg', 'ACTIVE'),
(@s_kitchen, (SELECT id FROM categories WHERE name='Kitchen Tools'), 'Stainless Steel Pav Bhaji & Potato Masher', 'MIV-KTL-005', 'SteelCraft', 'Wide-plate perforated masher built for smooth bhaji and dal mashing.', 239.00, 349.00, 48, '/images/products/p50.svg', 'ACTIVE'),
-- Home Essentials
(@s_home, (SELECT id FROM categories WHERE name='Home Essentials'), 'Ceramic Marble-Effect Coaster Set (4 pcs)', 'MIV-HOM-001', 'BlueHaven', 'Absorbent ceramic drink coasters with cork underside and blue veining.', 349.00, 499.00, 44, '/images/products/p51.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Home Essentials'), 'Woven Cotton Table Placemats (Set of 4)', 'MIV-HOM-002', 'BlueHaven', 'Machine-washable braided cotton dining mats for everyday meals.', 499.00, 699.00, 32, '/images/products/p52.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Home Essentials'), 'Nordic Matte Desk Organizer Caddy', 'MIV-HOM-003', 'DeskAura', 'Compact multi-slot study and work desk holder for stationery and remotes.', 379.00, 529.00, 40, '/images/products/p53.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Home Essentials'), 'Minimalist Blue Glass Flower Vase', 'MIV-HOM-004', 'BlueHaven', 'Tinted sky-blue ribbed glass tabletop vase for fresh or dried florals.', 449.00, 649.00, 28, '/images/products/p54.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Home Essentials'), 'Microfiber Kitchen Dish Drying Mat', 'MIV-HOM-005', 'BlueHaven', 'Quick-dry cushioned absorbent counter mat that folds flat inside drawers.', 249.00, 349.00, 55, '/images/products/p55.svg', 'ACTIVE'),
-- Storage Accessories
(@s_home, (SELECT id FROM categories WHERE name='Storage Accessories'), 'Airtight Modular Pantry Jars (Set of 4)', 'MIV-STR-001', 'BlueHaven', 'BPA-free crystal-clear stackable dry-fruit and pulse containers with snap lids.', 699.00, 949.00, 30, '/images/products/p56.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Storage Accessories'), 'Rotating 360° Countertop Spice Rack', 'MIV-STR-002', 'SteelCraft', 'Two-tier lazy-susan turntable organizer for oils and spice jars.', 599.00, 829.00, 26, '/images/products/p57.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Storage Accessories'), 'Foldable Linen Wardrobe Organizer Box', 'MIV-STR-003', 'BlueHaven', 'Breathable fabric storage bin with reinforced walls and stitched handles.', 429.00, 599.00, 38, '/images/products/p58.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Storage Accessories'), 'Acrylic Drawer Divider Set (4 pcs)', 'MIV-STR-004', 'DeskAura', 'Clear adjustable tray dividers for cutlery, jewellery, or stationery.', 349.00, 499.00, 42, '/images/products/p59.svg', 'ACTIVE'),
(@s_home, (SELECT id FROM categories WHERE name='Storage Accessories'), 'Under-Shelf Steel Hanging Basket', 'MIV-STR-005', 'SteelCraft', 'Slide-on powder-coated wire rack for mugs, foils and napkins.', 329.00, 449.00, 46, '/images/products/p60.svg', 'ACTIVE');
