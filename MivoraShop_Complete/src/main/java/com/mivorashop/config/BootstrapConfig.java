package com.mivorashop.config;

import com.mivorashop.entity.*;
import com.mivorashop.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Configuration
public class BootstrapConfig {

    @Bean
    public CommandLineRunner seedApplication(
            UserRepository userRepo,
            AdminRepository adminRepo,
            SellerRepository sellerRepo,
            CategoryRepository categoryRepo,
            ProductRepository productRepo,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword,
            @Value("${app.admin.name:MivoraShop Admin}") String adminName,
            @Value("${app.admin.phone:9000000000}") String adminPhone) {

        return args -> seed(userRepo, adminRepo, sellerRepo, categoryRepo, productRepo,
                passwordEncoder, adminEmail, adminPassword, adminName, adminPhone);
    }

    @Transactional
    public void seed(UserRepository userRepo,
                     AdminRepository adminRepo,
                     SellerRepository sellerRepo,
                     CategoryRepository categoryRepo,
                     ProductRepository productRepo,
                     PasswordEncoder passwordEncoder,
                     String adminEmail,
                     String adminPassword,
                     String adminName,
                     String adminPhone) {

        // 1. Optional Admin bootstrap from environment variables (no hardcoded admin password)
        if (adminEmail != null && !adminEmail.isBlank()
                && adminPassword != null && !adminPassword.isBlank()) {
            String normalized = adminEmail.trim().toLowerCase();
            if (!userRepo.existsByEmailIgnoreCase(normalized)) {
                User adminUser = userRepo.save(new User(
                        adminName.trim(), normalized, adminPhone,
                        passwordEncoder.encode(adminPassword), "ADMIN", "ACTIVE"));
                adminRepo.save(new Admin(adminUser, "Platform Operations"));
                System.out.println("[MivoraShop] Admin account created from environment: " + normalized);
            }
        } else if (userRepo.countByRole("ADMIN") == 0) {
            System.out.println("[MivoraShop] No admin account exists yet. Set APP_ADMIN_EMAIL and APP_ADMIN_PASSWORD env vars to bootstrap one.");
        }

        // 2. Ensure the 12 core categories exist
        List<String[]> catDefs = List.of(
                new String[]{"Earrings", "Handcrafted jhumkas, studs, hoops and festive drop earrings", "sparkles"},
                new String[]{"Bangles", "Silk-thread, oxidized silver, glass and brass bangle sets", "circle-dot"},
                new String[]{"Bracelets", "Minimalist cuffs, charm bracelets and everyday wristwear", "link"},
                new String[]{"Rings", "Adjustable statement rings, solitaire bands and stackable sets", "gem"},
                new String[]{"Necklaces", "Layered chains, pearl pendants, chokers and ethnic necklaces", "heart"},
                new String[]{"Hair Accessories", "Claw clips, velvet scrunchies, pearl pins and satin headbands", "crown"},
                new String[]{"Kitchen Utensils", "Daily stainless steel, wooden and ceramic kitchen essentials", "utensils"},
                new String[]{"Ladles", "Deep soup ladles, serving karchis, oil skimmers and gravy spoons", "soup"},
                new String[]{"Spoons", "Dining spoons, measuring sets, spice spoons and dessert cutlery", "spoon"},
                new String[]{"Kitchen Tools", "Peelers, whisks, graters, mashers, tongs and prep gadgets", "wrench"},
                new String[]{"Home Essentials", "Coasters, trays, desk organizers, linen cloths and ambient accents", "home"},
                new String[]{"Storage Accessories", "Airtight jars, spice racks, wardrobe pouches and stackable boxes", "box"}
        );

        Map<String, Category> categoryMap = new LinkedHashMap<>();
        for (String[] def : catDefs) {
            Category c = categoryRepo.findByNameIgnoreCase(def[0])
                    .orElseGet(() -> categoryRepo.save(new Category(def[0], def[1], def[2])));
            categoryMap.put(def[0], c);
        }

        // 3. Seed sample marketplace sellers & 60 realistic products (all <= ₹1,000) if catalog is empty
        if (productRepo.count() > 0) {
            return;
        }

        String randomSeedPass = UUID.randomUUID().toString();
        String demoSellerPass = System.getenv("APP_DEMO_SELLER_PASSWORD");
        String effectiveSellerPass = (demoSellerPass != null && !demoSellerPass.isBlank())
                ? demoSellerPass : randomSeedPass;

        Seller jewels = ensureSeller(userRepo, sellerRepo, passwordEncoder,
                "Kavya Nair", "jewels.partner@mivorashop.local", "9840100101",
                effectiveSellerPass, "Royal Aura Jewels",
                "14 Anna Nagar Main Road, Chennai, Tamil Nadu - 600040",
                "Curated fashion jewellery, festive earrings, bangles, bracelets, rings, necklaces & hair styling pieces.");

        Seller kitchen = ensureSeller(userRepo, sellerRepo, passwordEncoder,
                "Rohan Kulkarni", "kitchen.partner@mivorashop.local", "9822100202",
                effectiveSellerPass, "SteelCraft Kitchen Studio",
                "28 FC Road, Shivajinagar, Pune, Maharashtra - 411005",
                "Premium food-grade stainless steel utensils, ladles, spoons and ergonomic Indian kitchen tools.");

        Seller home = ensureSeller(userRepo, sellerRepo, passwordEncoder,
                "Meera Deshmukh", "home.partner@mivorashop.local", "9845100303",
                effectiveSellerPass, "BlueHaven Home Living",
                "72 Indiranagar 100 Feet Road, Bengaluru, Karnataka - 560038",
                "Minimalist home essentials, pantry containers, organizers and smart storage accessories.");

        // 60 Products (5 per category, every price strictly <= ₹1,000)
        List<SeedProduct> catalog = List.of(
                // 1. Earrings (p01 - p05)
                sp(jewels, "Earrings", "Kundan Pearl Dome Jhumkas", "MIV-EAR-001", "Royal Aura", 349, 499, 45, "Hand-finished antique gold jhumkas accented with creamy freshwater-look pearls and mirror kundan drops.", "p01.svg"),
                sp(jewels, "Earrings", "Sapphire Blue Crystal Studs", "MIV-EAR-002", "Royal Aura", 229, 349, 60, "Lightweight royal blue faceted crystal stud earrings with hypoallergenic stainless steel posts.", "p02.svg"),
                sp(jewels, "Earrings", "Oxidized Silver Lotus Hoops", "MIV-EAR-003", "KalaCraft", 199, 299, 50, "Artisan-carved oxidized silver-tone hoop earrings featuring delicate lotus motifs for daily wear.", "p03.svg"),
                sp(jewels, "Earrings", "Minimalist Twisted Gold Hoops", "MIV-EAR-004", "Aurelia", 279, 399, 40, "Chunky hollow-core twisted gold-plated hoops that stay featherlight from office hours to evening dinners.", "p04.svg"),
                sp(jewels, "Earrings", "Rose Quartz Teardrop Danglers", "MIV-EAR-005", "Veloura", 399, 549, 30, "Graceful teardrop dangle earrings set with soft quartz stones and slender plated hooks.", "p05.svg"),

                // 2. Bangles (p06 - p10)
                sp(jewels, "Bangles", "Royal Blue Silk Thread Bangle Set (12 pcs)", "MIV-BAN-001", "Royal Aura", 449, 649, 35, "Hand-wrapped silk thread bangles in navy, sky and silver zari finish — ideal for festive outfits.", "p06.svg"),
                sp(jewels, "Bangles", "Antique Temple Gold Kadas (Pair)", "MIV-BAN-002", "KalaCraft", 599, 799, 25, "Openable hinged brass kada bangles with traditional floral engraving and matte antique gold polish.", "p07.svg"),
                sp(jewels, "Bangles", "Oxidized Ghungroo Charm Bangles (Set of 4)", "MIV-BAN-003", "Banjara", 329, 449, 40, "Bohemian oxidized bangles strung with tiny melodic ghungroo bells that pair with kurtis and denim.", "p08.svg"),
                sp(jewels, "Bangles", "Velvet Glass Festive Bangles (24 pcs)", "MIV-BAN-004", "Noorani", 269, 399, 55, "Smooth matte-velvet glass bangles in midnight blue and ice silver shades for weddings and celebrations.", "p09.svg"),
                sp(jewels, "Bangles", "Pearl Border Bridal Chudi Set", "MIV-BAN-005", "Veloura", 549, 749, 20, "Refined slim bangles framed with micro-pearl clusters and rhodium-plated accent bands.", "p10.svg"),

                // 3. Bracelets (p11 - p15)
                sp(jewels, "Bracelets", "Evil Eye Blue Enamel Link Bracelet", "MIV-BRC-001", "Royal Aura", 249, 379, 50, "Dainty adjustable chain bracelet featuring a glossy royal blue enamel evil-eye charm.", "p11.svg"),
                sp(jewels, "Bracelets", "Hammered Rose Gold Open Cuff", "MIV-BRC-002", "Aurelia", 349, 499, 38, "Minimalist textured open cuff bracelet designed to stack effortlessly with wristwatches.", "p12.svg"),
                sp(jewels, "Bracelets", "Freshwater Pearl Stretch Bracelet", "MIV-BRC-003", "Veloura", 299, 449, 42, "Classic glossy baroque-style pearl strand on a durable clear elastic cord for instant elegance.", "p13.svg"),
                sp(jewels, "Bracelets", "Sterling-Look Infinity Chain Bracelet", "MIV-BRC-004", "Lumea", 219, 329, 60, "Silver-plated slender bracelet centered with a sparkling cubic zirconia infinity emblem.", "p14.svg"),
                sp(jewels, "Bracelets", "Celestial Star & Moon Charm Bracelet", "MIV-BRC-005", "Lumea", 289, 399, 45, "Playful layered wrist bracelet adorned with miniature crescent moon and navy-stone star charms.", "p15.svg"),

                // 4. Rings (p16 - p20)
                sp(jewels, "Rings", "Royal Sapphire Halo Adjustable Ring", "MIV-RNG-001", "Royal Aura", 259, 399, 55, "Deep navy oval solitaire surrounded by shimmering micro-pave crystals on a comfortable adjustable band.", "p16.svg"),
                sp(jewels, "Rings", "Stackable Minimalist Gold Rings (Set of 5)", "MIV-RNG-002", "Aurelia", 299, 449, 48, "Curated five-piece ring set with wave, twist, signet and solitaire profiles for mixed styling.", "p17.svg"),
                sp(jewels, "Rings", "Oxidized Silver Peacock Statement Ring", "MIV-RNG-003", "KalaCraft", 189, 279, 50, "Bold artisan-style adjustable cocktail ring sculpted with intricate feather textures.", "p18.svg"),
                sp(jewels, "Rings", "Freshwater Pearl Open Wrap Ring", "MIV-RNG-004", "Veloura", 219, 329, 40, "Twin-tip open wrap ring pairing a lustrous faux pearl with a crisp crystal teardrop.", "p19.svg"),
                sp(jewels, "Rings", "Blue Enamel Signet Pinky Ring", "MIV-RNG-005", "Lumea", 239, 349, 36, "Modern glossy enamel signet ring with smooth beveled edges and anti-tarnish protective coat.", "p20.svg"),

                // 5. Necklaces (p21 - p25)
                sp(jewels, "Necklaces", "Layered Gold Coin Medallion Necklace", "MIV-NCK-001", "Aurelia", 499, 699, 32, "Two-tier delicate chain necklace completed with brushed minimalist medallion pendants.", "p21.svg"),
                sp(jewels, "Necklaces", "Pearl Drop Y-Chain Pendant Necklace", "MIV-NCK-002", "Veloura", 379, 549, 44, "Refined lariat-inspired necklace crafted with a single luminous pearl drop on an adjustable clasp.", "p22.svg"),
                sp(jewels, "Necklaces", "Royal Kundan Velvet Choker Set", "MIV-NCK-003", "Royal Aura", 799, 999, 20, "Statement bridal-inspired choker necklace inlaid with brilliant kundan stones and matching dori tie.", "p23.svg"),
                sp(jewels, "Necklaces", "Blue Teardrop Solitaire Pendant", "MIV-NCK-004", "Lumea", 349, 499, 46, "Delicate rhodium-finished box chain showcasing an ocean-blue pear-cut crystal pendant.", "p24.svg"),
                sp(jewels, "Necklaces", "Oxidized Tribal Beaded Mala Necklace", "MIV-NCK-005", "KalaCraft", 459, 649, 28, "Artisanal antique silver-tone long necklace finished with woven thread tassels and fine beadwork.", "p25.svg"),

                // 6. Hair Accessories (p26 - p30)
                sp(jewels, "Hair Accessories", "Matte Royal Blue Claw Clip Duo", "MIV-HAR-001", "Veloura", 179, 269, 70, "Strong non-slip matte jumbo hair claw clips engineered to hold thick and medium hair all day.", "p26.svg"),
                sp(jewels, "Hair Accessories", "Pure Satin Scrunchie Gift Set (6 pcs)", "MIV-HAR-002", "Aurelia", 249, 349, 65, "Friction-free silky satin scrunchies in navy, sky blue, ice silver and ivory to minimize breakage.", "p27.svg"),
                sp(jewels, "Hair Accessories", "Pearl Embellished Bobby Pin Set (8 pcs)", "MIV-HAR-003", "Royal Aura", 199, 299, 55, "Chic pearl-cluster bridal and party hair pins for buns, waves and sleek side-part styling.", "p28.svg"),
                sp(jewels, "Hair Accessories", "Knotted Velvet Padded Headband", "MIV-HAR-004", "Lumea", 219, 319, 50, "Soft cushioned navy velvet hairband with pinch-free flexible lining for effortless sophistication.", "p29.svg"),
                sp(jewels, "Hair Accessories", "Crystal Floral Side Hair Comb", "MIV-HAR-005", "KalaCraft", 299, 429, 35, "Sculpted metallic floral side comb dotted with sky-tinted crystals for festive hairstyles.", "p30.svg"),

                // 7. Kitchen Utensils (p31 - p35)
                sp(kitchen, "Kitchen Utensils", "Heavy-Gauge Stainless Steel Tope (1.5L)", "MIV-KUT-001", "SteelCraft", 549, 749, 30, "Mirror-polished induction-friendly patila vessel ideal for boiling milk, tea and everyday curries.", "p31.svg"),
                sp(kitchen, "Kitchen Utensils", "Tri-Ply Tadka Pan with Cool Handle", "MIV-KUT-002", "SteelCraft", 499, 679, 34, "Balanced small seasoning pan built for even spice tempering with a riveted heat-resistant grip.", "p32.svg"),
                sp(kitchen, "Kitchen Utensils", "Sheesham Wood Roti Rolling Pin (Belan)", "MIV-KUT-003", "GraminHome", 279, 399, 48, "Smooth hand-turned solid rosewood belan crafted for effortless chapatis and puris.", "p33.svg"),
                sp(kitchen, "Kitchen Utensils", "Steel Mixing Bowl Trio (Nested Set)", "MIV-KUT-004", "SteelCraft", 699, 899, 26, "Three deep food-grade stainless steel bowls for kneading dough, tossing salads and marinating.", "p34.svg"),
                sp(kitchen, "Kitchen Utensils", "Ceramic Butter Dish with Bamboo Lid", "MIV-KUT-005", "BlueHaven", 429, 579, 32, "Minimalist royal-accented stoneware butter box with silicone-sealed bamboo cover.", "p35.svg"),

                // 8. Ladles (p36 - p40)
                sp(kitchen, "Ladles", "Deep Stainless Steel Soup Ladle (120ml)", "MIV-LAD-001", "SteelCraft", 199, 279, 60, "One-piece brushed stainless steel karchi with pouring lip and cool-touch hanging handle.", "p36.svg"),
                sp(kitchen, "Ladles", "Perforated Skimmer Ladle (Jhara)", "MIV-LAD-002", "SteelCraft", 229, 329, 52, "Wide slotted frying skimmer that drains excess oil swiftly from puris, pakoras and fries.", "p37.svg"),
                sp(kitchen, "Ladles", "Heat-Safe Silicone Gravy Ladle", "MIV-LAD-003", "ChefLine", 259, 369, 46, "BPA-free navy silicone ladle safe for non-stick kadhais and high-heat simmering up to 230°C.", "p38.svg"),
                sp(kitchen, "Ladles", "Long-Handle Dal Serving Ladle Set (2 pcs)", "MIV-LAD-004", "SteelCraft", 349, 469, 40, "Matched deep dal ladle and flat rice server crafted from rust-resistant 304 stainless steel.", "p39.svg"),
                sp(kitchen, "Ladles", "Teak Wood Handcrafted Curry Ladle", "MIV-LAD-005", "GraminHome", 289, 399, 35, "Naturally oiled solid teak ladle that protects cookware coatings and brings warmth to the table.", "p40.svg"),

                // 9. Spoons (p41 - p45)
                sp(kitchen, "Spoons", "Stainless Steel Dinner Spoon Set (12 pcs)", "MIV-SPN-001", "SteelCraft", 399, 549, 45, "Mirror-finish balanced dining spoons with smooth rounded edges and dishwasher-safe durability.", "p41.svg"),
                sp(kitchen, "Spoons", "Color-Coded Measuring Spoon Set (6 pcs)", "MIV-SPN-002", "ChefLine", 169, 249, 65, "Snap-ring precision measuring spoons from 1/4 tsp to 1 tbsp with clear embossed markings.", "p42.svg"),
                sp(kitchen, "Spoons", "Mini Brass Masala Dabba Spoons (Set of 6)", "MIV-SPN-003", "GraminHome", 249, 349, 40, "Compact traditional spice spoons sized cleanly for everyday masala tins and pickle jars.", "p43.svg"),
                sp(kitchen, "Spoons", "Long-Handle Ice Cream & Sundae Spoons (6 pcs)", "MIV-SPN-004", "SteelCraft", 299, 429, 38, "Slender tall-glass spoons ideal for milkshakes, cold coffee, lassi and layered desserts.", "p44.svg"),
                sp(kitchen, "Spoons", "Bamboo Salad & Stirring Spoon Duo", "MIV-SPN-005", "BlueHaven", 219, 319, 42, "Eco-friendly lightweight bamboo mixing and serving spoons gentle on ceramic and coated pans.", "p45.svg"),

                // 10. Kitchen Tools (p46 - p50)
                sp(kitchen, "Kitchen Tools", "Ergonomic Y-Shape Vegetable Peeler", "MIV-KTL-001", "ChefLine", 149, 229, 75, "Razor-sharp dual-edge stainless steel peeler with non-slip navy grip for potatoes, carrots and fruits.", "p46.svg"),
                sp(kitchen, "Kitchen Tools", "Heavy-Duty Balloon Hand Whisk (10 inch)", "MIV-KTL-002", "SteelCraft", 189, 269, 58, "Stiff-wire stainless whisk designed to whip batter, curd, lassi and eggs rapidly without clumping.", "p47.svg"),
                sp(kitchen, "Kitchen Tools", "4-Sided Stainless Steel Box Grater", "MIV-KTL-003", "SteelCraft", 329, 449, 40, "Sturdy countertop grater with coarse, fine, ribbon and zesting blades plus silicone base ring.", "p48.svg"),
                sp(kitchen, "Kitchen Tools", "Locking Silicone-Tip Kitchen Tongs", "MIV-KTL-004", "ChefLine", 269, 379, 50, "Spring-loaded steel tongs with scalloped heat-proof tips for grilling, tossing and serving safely.", "p49.svg"),
                sp(kitchen, "Kitchen Tools", "Stainless Steel Pav Bhaji & Potato Masher", "MIV-KTL-005", "SteelCraft", 239, 349, 48, "Wide-plate perforated masher with sturdy offset handle built for smooth bhaji and dal mashing.", "p50.svg"),

                // 11. Home Essentials (p51 - p55)
                sp(home, "Home Essentials", "Ceramic Marble-Effect Coaster Set (4 pcs)", "MIV-HOM-001", "BlueHaven", 349, 499, 44, "Absorbent ceramic drink coasters with cork underside and subtle royal blue veining.", "p51.svg"),
                sp(home, "Home Essentials", "Woven Cotton Table Placemats (Set of 4)", "MIV-HOM-002", "BlueHaven", 499, 699, 32, "Machine-washable braided cotton dining mats that elevate everyday breakfasts and dinners.", "p52.svg"),
                sp(home, "Home Essentials", "Nordic Matte Desk Organizer Caddy", "MIV-HOM-003", "DeskAura", 379, 529, 40, "Compact multi-slot study and work desk holder for pens, remotes, notebooks and spectacles.", "p53.svg"),
                sp(home, "Home Essentials", "Minimalist Blue Glass Flower Vase", "MIV-HOM-004", "BlueHaven", 449, 649, 28, "Tinted sky-blue ribbed glass tabletop vase that suits fresh stems, pampas grass or dried florals.", "p54.svg"),
                sp(home, "Home Essentials", "Microfiber Kitchen Dish Drying Mat", "MIV-HOM-005", "BlueHaven", 249, 349, 55, "Quick-dry cushioned absorbent counter mat that folds flat inside any kitchen drawer.", "p55.svg"),

                // 12. Storage Accessories (p56 - p60)
                sp(home, "Storage Accessories", "Airtight Modular Pantry Jars (Set of 4)", "MIV-STR-001", "BlueHaven", 699, 949, 30, "BPA-free crystal-clear stackable dry-fruit, pulse and cereal containers with silicone snap lids.", "p56.svg"),
                sp(home, "Storage Accessories", "Rotating 360° Countertop Spice Rack", "MIV-STR-002", "SteelCraft", 599, 829, 26, "Two-tier smooth lazy-susan turntable organizer keeping cooking oils and spice bottles within reach.", "p57.svg"),
                sp(home, "Storage Accessories", "Foldable Linen Wardrobe Organizer Box", "MIV-STR-003", "BlueHaven", 429, 599, 38, "Breathable fabric storage bin with reinforced cardboard walls and stitched carry handles.", "p58.svg"),
                sp(home, "Storage Accessories", "Acrylic Drawer Divider Set (4 pcs)", "MIV-STR-004", "DeskAura", 349, 499, 42, "Clear adjustable tray dividers for neatly sorting cutlery, jewellery, makeup or stationery.", "p59.svg"),
                sp(home, "Storage Accessories", "Under-Shelf Steel Hanging Basket", "MIV-STR-005", "SteelCraft", 329, 449, 46, "Slide-on powder-coated wire rack that unlocks instant extra storage for mugs, foils and napkins.", "p60.svg")
        );

        for (SeedProduct sp : catalog) {
            Product p = new Product();
            p.setSeller(sp.seller);
            p.setCategory(categoryMap.get(sp.category));
            p.setName(sp.name);
            p.setSku(sp.sku);
            p.setBrand(sp.brand);
            p.setPrice(BigDecimal.valueOf(sp.price).setScale(2));
            p.setOriginalPrice(BigDecimal.valueOf(sp.originalPrice).setScale(2));
            p.setStock(sp.stock);
            p.setLowStockThreshold(5);
            p.setDescription(sp.description);
            p.setImageUrl("/images/products/" + sp.img);
            p.setStatus("ACTIVE");
            productRepo.save(p);
        }

        System.out.println("[MivoraShop] Seeded 12 categories, 3 approved sellers, and " + catalog.size() + " products (all <= ₹1,000).");
    }

    private Seller ensureSeller(UserRepository userRepo, SellerRepository sellerRepo,
                                PasswordEncoder encoder, String ownerName, String email, String phone,
                                String password, String shopName, String shopAddress, String details) {
        User u = userRepo.findByEmailIgnoreCase(email).orElseGet(() -> userRepo.save(
                new User(ownerName, email, phone, encoder.encode(password), "SELLER", "APPROVED")));
        return sellerRepo.findByUserId(u.getId()).orElseGet(() -> sellerRepo.save(
                new Seller(u, shopName, shopAddress, details, "APPROVED")));
    }

    private record SeedProduct(Seller seller, String category, String name, String sku, String brand,
                               int price, int originalPrice, int stock, String description, String img) {}

    private static SeedProduct sp(Seller s, String c, String n, String sku, String b,
                                  int p, int op, int st, String d, String img) {
        return new SeedProduct(s, c, n, sku, b, p, op, st, d, img);
    }
}
