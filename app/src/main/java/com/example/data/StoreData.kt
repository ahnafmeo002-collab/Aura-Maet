package com.example.data

data class Product(
    val id: Int,
    val name: String,
    val price: Double,
    val rating: Double,
    val image: String,
    val badge: String? = null,
    val brand: String,
    val category: String, // e.g. "Ultrabooks", "Gaming Laptops", "Workstations" or others
    val originalPrice: Double? = null,
    val discount: String? = null,
    val description: String = "Enterprise-grade performance with sleek aerospace aluminum chassis."
)

data class CartItem(
    val product: Product,
    val quantity: Int
)

enum class ScreenId {
    HOME,
    LAPTOPS,
    CART
}

object StoreData {
    val laptops = listOf(
        Product(
            id = 1,
            name = "AuraBook Pro 14",
            price = 1499.00,
            rating = 4.9,
            image = "https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&q=80&w=800",
            badge = "Best Seller",
            brand = "AuraTech",
            category = "Ultrabooks",
            description = "High-performance ultrabook packed into a light, premium titanium alloy body perfect for multitasking and high productivity in mobile workspaces."
        ),
        Product(
            id = 2,
            name = "Zenith X-Flow Gaming",
            price = 2199.00,
            rating = 4.8,
            image = "https://images.unsplash.com/photo-1603302576837-37561b2e2302?auto=format&fit=crop&q=80&w=800",
            badge = "New",
            brand = "Zenith",
            category = "Gaming Laptops",
            description = "A powerful desktop replacement with a high refresh rate display, active dual-fans system, and mechanical keyboard to dominate execution workflows."
        ),
        Product(
            id = 3,
            name = "Lumina Air S2",
            price = 999.00,
            rating = 4.7,
            image = "https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?auto=format&fit=crop&q=80&w=800",
            brand = "Lumina",
            category = "Ultrabooks",
            description = "Feather-light construction featuring silent fanless cooling, highly precise trackpad, and vivid display options built for the remote creative professional."
        ),
        Product(
            id = 4,
            name = "Titan Workstation G9",
            price = 3499.00,
            rating = 5.0,
            image = "https://images.unsplash.com/photo-1593642632823-8f785ba67e45?auto=format&fit=crop&q=80&w=800",
            badge = "Pro",
            brand = "Zenith",
            category = "Workstations",
            description = "Our absolute flagship computing hub. Houses an exceptional enterprise CPU with massive RAM options. Built to process data, test code, or run virtual environments with high reliability."
        ),
        Product(
            id = 5,
            name = "Nano Slate Hybrid",
            price = 749.00,
            rating = 4.5,
            image = "https://images.unsplash.com/photo-1531297484001-80022131f5a1?auto=format&fit=crop&q=80&w=800",
            badge = "Sale",
            brand = "AuraTech",
            category = "Ultrabooks",
            description = "Highly versatile 2-in-1 slate hybrid that effortlessly transforms from a tablet comfort frame to a full development setup."
        ),
        Product(
            id = 6,
            name = "AuraBook Lite",
            price = 599.00,
            rating = 4.3,
            image = "https://images.unsplash.com/photo-1541807084-5c52b6b3adef?auto=format&fit=crop&q=80&w=800",
            brand = "AuraTech",
            category = "Ultrabooks",
            description = "Accessible yet exceptionally robust daily companion. Exceptional engineering with rich battery life for learning, document drafts, and cloud computing operations on a budget."
        ),
        Product(
            id = 7,
            name = "Zenith Ultra Slim",
            price = 1299.00,
            rating = 4.6,
            image = "https://images.unsplash.com/photo-1496181130204-7552cc14b1b0?auto=format&fit=crop&q=80&w=800",
            brand = "Zenith",
            category = "Ultrabooks",
            description = "An ultra-thin bezel design. Maximizes horizontal layout space, utilizing premium display panels and immediate responsive keyboards."
        ),
        Product(
            id = 8,
            name = "Voyager Rugged 15",
            price = 1799.00,
            rating = 4.8,
            image = "https://images.unsplash.com/photo-1611186871348-b1ce696e52c9?auto=format&fit=crop&q=80&w=800",
            brand = "AuraTech",
            category = "Workstations",
            description = "Drop-safe, spill-safe, and ready for field work. Houses high-grade ports and institutional networking modules that keep teams connected in remote field centers."
        ),
        Product(
            id = 9,
            name = "Streamer Plus 4K",
            price = 1100.00,
            rating = 4.7,
            image = "https://images.unsplash.com/photo-1522202176988-66273c2fd55f?auto=format&fit=crop&q=80&w=800",
            badge = "Staff Pick",
            brand = "Lumina",
            category = "Gaming Laptops",
            description = "Beautiful bright display and graphics rendering engine, curated for livestreamers, video creators, and hardware-intensive tasks."
        ),
        Product(
            id = 10,
            name = "CodeMaster Pro",
            price = 1850.00,
            rating = 4.9,
            image = "https://images.unsplash.com/photo-1542744094-3a31f103e35f?auto=format&fit=crop&q=80&w=800",
            brand = "Zenith",
            category = "Workstations",
            description = "Meticulously optimized keyboard and a high contrast display panel, customized for software developers who write code hours at a time."
        ),
        Product(
            id = 11,
            name = "Mini Desk Hub",
            price = 899.00,
            rating = 4.4,
            image = "https://images.unsplash.com/photo-1498050108023-c5249f4df085?auto=format&fit=crop&q=80&w=800",
            brand = "Lumina",
            category = "Workstations",
            description = "A compact, highly functional mini computer offering multiple ports and dual display support for minimalist desktop productivity setups."
        ),
        Product(
            id = 12,
            name = "CloudGate Thin",
            price = 650.00,
            rating = 4.2,
            image = "https://images.unsplash.com/photo-1484788984921-03950022c9ef?auto=format&fit=crop&q=80&w=800",
            brand = "AuraTech",
            category = "Ultrabooks",
            description = "Sleek slate frame optimized for cloud workloads, enterprise software-as-a-service, and robust browser-based tooling workflows."
        )
    )

    val flashDeals = listOf(
        Product(
            id = 101,
            name = "Zenith Pro Headphones",
            price = 299.00,
            originalPrice = 499.00,
            rating = 4.8,
            brand = "Aura Audio",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuC9PvyFxCVNep9rKYVYDgyQcEe-MPnY2ae-AeB7WdGc1M1mseYQtJ5jEKPTTiI_XZqT9_OzxdtivrRiZHycj8eB8BfEBNLl3TKB8VNZu9v11IRqMWu1mDxbiZ6NPgPyIaKA3RL9NBtX1YDgopQMo9IAj9llu8J2pOselNrOMvaQpDTUwVQRFyrW2rjJ44iSIpSyqKVNJ9pBxuA6rYkasfgUHck8mWj8b45d3jjdbeUg30ImZbGZtGAn3xOfusmsFjeX77UGqdJH8jny",
            discount = "-40%",
            category = "Audio",
            description = "Premium wireless noise-canceling headphones in matte black finish, engineered to deliver absolute ambient silence and superb sound dynamics."
        ),
        Product(
            id = 102,
            name = "Horizon X Smartwatch",
            price = 149.00,
            originalPrice = 199.00,
            rating = 4.7,
            brand = "SmartWear",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuDQGgCU2_hs2e-oETfLhY1o66ZriapK3p0NPJWQ-R-wuOlgMQ4aUmSjpXlJojkNF-5oqUWWFFI0FG_xj0Q4tDub6R-u87JSOOj_aLIIQtEJfUlJgrZkJagVqrxb6TlVwHXa2gIAwIekl6WM4bfAfOasKxj_6T7BmMoVtETJ-OzcW0WUQ3AMuneWBuNx753axdobOlPjxN5uGeqYsCzTugDU-nmsgrkTDCfzkE1oGhg1Up58uG5XWRhWolmLRKTB7BwnrgaI2H-H_PWq",
            discount = "-25%",
            category = "Wearables",
            description = "Titanium frame design with integrated fitness and vitals sensors, featuring exceptional clear ambient daylight legibility."
        ),
        Product(
            id = 103,
            name = "Tactile Prime Keyboard",
            price = 85.00,
            originalPrice = 100.00,
            rating = 4.5,
            brand = "TechKey",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuBMEW9LkNCtY2jsllhzawXPqbxXwEN79eCYKL9OzKlXrBb26CY-kX67KQJGfQFtMw2CBXkqt8s4HZq2XpamGkaXz0JfVqLF9gy-28DueOfhmwXuOpz4oL-repyWUnzNIhgMOeeWghX-m5zAjdMVMVBg7xsik9GaZzvTnTIRhbepw80Hbinj04HtxHaqmipFyypIPMJPEO-i-F-WgOHnZ6x9rbPB0yssSxsTfGe3UJhMM5C7jEmpCAD4Uwq3dbQV-OG8hJtn6TOu-bSQ",
            discount = "-15%",
            category = "Accessories",
            description = "High precision, tactile ergonomic mechanical keyboard. Equipped with discrete customizable backlight arrays for streamlined operation."
        ),
        Product(
            id = 104,
            name = "RetroSnap 4K Camera",
            price = 125.00,
            originalPrice = 250.00,
            rating = 4.6,
            brand = "Optics",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuCTjwzdV91C99EXCuPXnzaTl7IcYpa61fmk1gvQMYVXICMYVeYWl-m0onuG0jMEdWM38TSX8hOvinZsXNHMRU6uCj23YVnDlbQhVCw8U22nRaRenYDzvHNNZuX83uaEFM4Hx_xj6mDz5tuQNguBt_xDXqECnt4oBSuNj3GF6U59sXffpaXZCGH7oNoF0sJ6BYPbKE4uQolJ_wpRT9xFgv-HYRhAC_YTQwLe7Nv6LyaVgaS8hcnu6G-SM0S1n-rLNJDdnokIYDl8yi5H",
            discount = "-50%",
            category = "Cameras",
            description = "Elegant modern-vintage instant film camera that captures premium crisp 4K colors and features intuitive simple dial controls."
        )
    )

    val trendingNow = listOf(
        Product(
            id = 201,
            name = "Executive Leather Briefcase",
            price = 189.00,
            rating = 4.8,
            brand = "Aura Style",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuDx-6ICnoOOSQhl1oXTkljJHiCFJXU1yJahpUzCFMWaoqMxxqTMeBrMhzD5010u1gMBILFE6op_NAECRRLTE_zApI216QERlmAkJJBovp63ySN2hOUjzLDoedoaBdNH_KGH8YI_3jFW9JGMGn_jRjzj8tsY5o4hAR0XnXtMjD0yXNocc1W1KZmnElV7H6CIjqewCQuprqlLLMaXoW2Je6KxY1hLyMd22ePKjBiJfTUXWavU9xSrxYBCPULcsJa8Mi4C6cFh55osy41p",
            category = "Fashion",
            description = "Italian mahogany leather briefcase featuring reinforced security brass buckles and internal compartments tailormade for luxury notebooks up to 15\"."
        ),
        Product(
            id = 202,
            name = "Minimalist Slate Watch",
            price = 120.00,
            rating = 4.7,
            brand = "Aura Mart",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuCsW_Q8OSumjcyM9Tfj2HhoXIfixOYLB-b269IQGaKKcYB2yd5keol3y5CiW9zk88omvP-mTVg29ACQ3_4Sr5wwzRY7sX5rsxwA2xsJQmQSC2JcXn_rPSClxbuEoPb0m_DOsAbKwTUrTRP15LKg-4Clts7dVe65J5wgH0MV_dlkipXZmkuLN4iOLKkTdrvt63e9z0xL6T_YmvtauQ0fj5c8JqSOvWvxa_2h4qD3x6pNGzOU3hq-WMgZDzkmMPm4lhirCfpV3MHnzJlB",
            category = "Fashion",
            description = "Understated dial architecture complete with dynamic self-winding micro-gears, combining technical authority with beautiful minimalistic slate tones."
        ),
        Product(
            id = 203,
            name = "Luminous Radiance Set",
            price = 75.00,
            rating = 4.6,
            brand = "Aura Beauty",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuDF4Hj5rlP0Nk1Vz8fKoo5zKdCp4JTpgKh6h1W82hNtXI5XU8vIg7NkTPFwsHUlr9fy0CJPHduXw5wEMpFYVA3PL7iXWyaFqIgf0Cu2pgbonG5t2YXEtFKKA1knHgfHUygrb1hD0R5VSNHGqYg1hdiJCZU2CVnQyl71F4ZaPdVFFoWCxuVmd0ik3opbeDuzErk3FFLf6L9i0gagIWE_bXBIGSdDCrqDewXZlBIGxvvBqq1ogkBj-OIAGwVlZaj13ysxyFAOsqiZyGmo",
            category = "Beauty",
            description = "Elite nourishing serum system formulated with natural active botanicals. Packed inside clinical UV-protection glass jars to preserve ultimate potency."
        ),
        Product(
            id = 204,
            name = "Infinity View Home Cinema",
            price = 1299.00,
            rating = 4.9,
            brand = "Aura Vision",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuDU-fTxF8hgnldRQC0oBaGUcjDY_B_D08jgeBxHE8KNoOTPBJX7e1RGTojSdvQXPjtlkkit9aHFT850G8BVTRy9rqMFx_nkPdgsN7fVmX2Wkvx1Eh7gvNahYsd1upytDiLBilFXOKomGFVwTme7lIkUs-fsFYwem5QGpfBbJOu6DWxZe3ppA75yXbgLkYdHhPXAA5RHyegAdl2edFRHemArruBo_1xLQi3ZgpGQgkVKtSh2n5yqRBkIvXo_1jdLWceA1fKBLuvoNRZD",
            category = "Electronics",
            description = "Vivid micro-LED home projector capable of outputting brilliant 4K HDR streams over 150-inches on neutral wall vectors."
        ),
        Product(
            id = 205,
            name = "ProCapture Z7 Body",
            price = 2450.00,
            rating = 4.9,
            brand = "Aura Optics",
            image = "https://lh3.googleusercontent.com/aida-public/AB6AXuA_FDRx3zrwM36o6umB1uB2cacG9PFpCJRiw-DqvZ2pN5e8TEMfnLMEBPCAHfinMv4Hj7KpdnnV7BH7MLWb9gkn7fTy4NV7bP1wMrRpj5jXKF_FaDUOWs8mAqXZwfWmm3pXg-f5PdA0Y5kxUEjL0V_9pILe76UNhE4isiZ-06f1tI27IRhWg7DUcPqJMFjwiI6zxrqK7An0fmHDg7pJl-7na1BKUJmMITCgXuNNPxGWesTy_R8gvZhQhIcXbg2j0TkVEFIPvGke_Hxq",
            category = "Electronics",
            description = "True mirrorless camera core for elite creators, boasting exceptional 45MP fast focus capability and flawless high-density dynamic range colors."
        )
    )

    val allProducts = laptops + flashDeals + trendingNow

    fun getProductById(id: Int): Product? {
        return allProducts.find { it.id == id }
    }
}
