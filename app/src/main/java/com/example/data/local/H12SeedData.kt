package com.example.data.local

object H12SeedData {

    val cafes: List<CafeEntity> = listOf(
        CafeEntity(
            id = "cafe_c1",
            shortCode = "C-1",
            name = "Concordia 1",
            zone = "Near Main Office & NBS Grounds",
            openHours = "08:00 AM – 09:00 PM",
            priceTier = "PKR 150 – 550",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_c2",
            shortCode = "C-2",
            name = "Concordia 2",
            zone = "Between SEECS & NBS",
            openHours = "08:00 AM – 09:30 PM",
            priceTier = "PKR 180 – 650",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_c3",
            shortCode = "C-3",
            name = "Concordia 3",
            zone = "Overlooking Sports Complex",
            openHours = "09:00 AM – 10:30 PM",
            priceTier = "PKR 120 – 500",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_c4",
            shortCode = "C-4",
            name = "Concordia 4",
            zone = "Near SMME & SNS Blocks",
            openHours = "08:30 AM – 08:30 PM",
            priceTier = "PKR 150 – 480",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_retro",
            shortCode = "RT",
            name = "Retro Cafe",
            zone = "Near Boys Hostels Sector",
            openHours = "11:00 AM – 01:00 AM",
            priceTier = "PKR 220 – 950",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_coffee_lounge",
            shortCode = "CL",
            name = "Coffee Lounge",
            zone = "Central Academic Walkway",
            openHours = "08:30 AM – 08:30 PM",
            priceTier = "PKR 250 – 850",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_margalla",
            shortCode = "MC",
            name = "Margalla Cafe",
            zone = "Adjacent to SADA",
            openHours = "09:00 AM – 08:00 PM",
            priceTier = "PKR 160 – 600",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        ),
        CafeEntity(
            id = "cafe_inno",
            shortCode = "IN",
            name = "Inno Cafe (NSTP)",
            zone = "National Science & Tech Park",
            openHours = "08:30 AM – 09:00 PM",
            priceTier = "PKR 300 – 1,200",
            overallRating = 0.0,
            tasteScore = 0.0,
            hygieneScore = 0.0,
            valueScore = 0.0,
            verifiedBy = "",
            lastVerifiedDate = "",
            reviewSummary = "",
            bannerImageKey = ""
        )
    )

    val menuItems: List<MenuItemEntity> = listOf(
        // C-1
        MenuItemEntity("m_c1_1", "cafe_c1", "Rolls & Parathas", "Chicken Tikka Roll Paratha", 280, true, ""),
        MenuItemEntity("m_c1_2", "cafe_c1", "Rolls & Parathas", "Aloo Paratha with Raita", 160, true, ""),
        MenuItemEntity("m_c1_3", "cafe_c1", "Breakfast & Desi", "Lahori Channay & Naan", 240, true, ""),
        MenuItemEntity("m_c1_4", "cafe_c1", "Beverages", "Mint Margarita Slush", 180, true, ""),
        MenuItemEntity("m_c1_5", "cafe_c1", "Beverages", "Cardamom Chai", 110, true, ""),
        // C-2
        MenuItemEntity("m_c2_1", "cafe_c2", "Chinese & Mains", "Chicken Chowmein (Full)", 420, true, ""),
        MenuItemEntity("m_c2_2", "cafe_c2", "Snacks", "Samosa Chaat Plate", 220, true, ""),
        MenuItemEntity("m_c2_3", "cafe_c2", "Bakery & Sandwiches", "Chicken Croissant-wich", 360, true, ""),
        MenuItemEntity("m_c2_4", "cafe_c2", "Bakery & Sandwiches", "Fudge Brownie Square", 200, true, ""),
        MenuItemEntity("m_c2_5", "cafe_c2", "Beverages", "Cold Coffee", 260, true, ""),
        // C-3
        MenuItemEntity("m_c3_1", "cafe_c3", "Beverages", "Signature Doodh Patti Chai", 120, true, ""),
        MenuItemEntity("m_c3_2", "cafe_c3", "Fast Food", "Masala Loaded Fries", 280, true, ""),
        MenuItemEntity("m_c3_3", "cafe_c3", "Fast Food", "Zinger Burger", 450, true, ""),
        MenuItemEntity("m_c3_4", "cafe_c3", "Beverages", "Fresh Seasonal Juice", 200, true, ""),
        // C-4
        MenuItemEntity("m_c4_1", "cafe_c4", "Desi Mains", "Single Chicken Biryani", 340, true, ""),
        MenuItemEntity("m_c4_2", "cafe_c4", "Desi Mains", "Chicken Pulao with Shami", 380, true, ""),
        MenuItemEntity("m_c4_3", "cafe_c4", "Snacks", "Club Sandwich", 320, true, ""),
        MenuItemEntity("m_c4_4", "cafe_c4", "Beverages", "Kashmiri Pink Tea", 150, true, ""),
        // Retro
        MenuItemEntity("m_rt_1", "cafe_retro", "Burgers", "Double Anda Shami Burger", 320, true, ""),
        MenuItemEntity("m_rt_2", "cafe_retro", "Pasta & Pizza", "Crunchy Alfredo Pasta", 580, true, ""),
        MenuItemEntity("m_rt_3", "cafe_retro", "Pasta & Pizza", "Chicken Fajita Pizza (Medium)", 920, true, ""),
        MenuItemEntity("m_rt_4", "cafe_retro", "Beverages", "Peach Iced Tea", 210, true, ""),
        // Coffee Lounge
        MenuItemEntity("m_cl_1", "cafe_coffee_lounge", "Chinese", "Chicken Manchurian & Fried Rice", 540, true, ""),
        MenuItemEntity("m_cl_2", "cafe_coffee_lounge", "Pasta", "White Sauce Penne Pasta", 560, true, ""),
        MenuItemEntity("m_cl_3", "cafe_coffee_lounge", "Wraps", "Grilled Chicken Shawarma", 310, true, ""),
        MenuItemEntity("m_cl_4", "cafe_coffee_lounge", "Coffee", "Cappuccino (Regular)", 290, true, ""),
        // Margalla Cafe
        MenuItemEntity("m_mc_1", "cafe_margalla", "Sandwiches", "Grilled Chicken Panini", 440, true, ""),
        MenuItemEntity("m_mc_2", "cafe_margalla", "Snacks", "Cheese Omelette Paratha", 240, true, ""),
        MenuItemEntity("m_mc_3", "cafe_margalla", "Beverages", "Iced Americano", 270, true, ""),
        // Inno Cafe
        MenuItemEntity("m_in_1", "cafe_inno", "Pizza & Grill", "Margherita Thin-Crust Pizza", 890, true, ""),
        MenuItemEntity("m_in_2", "cafe_inno", "Sandwiches", "Smoked Turkey & Cheese Ciabatta", 620, true, ""),
        MenuItemEntity("m_in_3", "cafe_inno", "Espresso Bar", "Flat White", 380, true, ""),
        MenuItemEntity("m_in_4", "cafe_inno", "Espresso Bar", "Iced Spanish Latte", 460, true, "")
    )

    val clubs: List<ClubEntity> = listOf(
        ClubEntity(
            id = "club_ncsc",
            acronym = "NCSC",
            name = "NUST Community Services Club",
            category = "Welfare & SDG",
            description = "Premier student welfare organization coordinating campus blood drives, winter clothing collections, literacy outreach, and community support across Islamabad.",
            schoolOrOffice = "Student Affairs Directorate, H-12",
            isActive = true,
            contactEmail = "ncsc@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_acm",
            acronym = "ACM",
            name = "ACM NUST Student Chapter",
            category = "Tech & Academic",
            description = "Computing and software engineering society hosting algorithmic coding contests, systems workshops, hackathons, and technical career panels.",
            schoolOrOffice = "SEECS, H-12",
            isActive = true,
            contactEmail = "acm.seecs@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_ieee",
            acronym = "IEEE",
            name = "IEEE NUST Student Branch",
            category = "Tech & Academic",
            description = "Technical engineering chapter advancing robotics, embedded systems, power engineering seminars, and student research symposiums.",
            schoolOrOffice = "SEECS & SMME, H-12",
            isActive = true,
            contactEmail = "ieee@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_nds",
            acronym = "NDS",
            name = "NUST Debating Society",
            category = "Arts & Debate",
            description = "Official parliamentary debating and public speaking body representing NUST in national and international declamation and BP tournaments.",
            schoolOrOffice = "S3H & Central Auditorium",
            isActive = true,
            contactEmail = "debating@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_dramatics",
            acronym = "NDRA",
            name = "NUST Dramatics Society",
            category = "Arts & Debate",
            description = "Performing arts society dedicated to stage plays, scriptwriting, direction, and inter-university theater festivals.",
            schoolOrOffice = "Jinnah Auditorium, H-12",
            isActive = true,
            contactEmail = "dramatics@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_nsdc",
            acronym = "NSDC",
            name = "NUST Skill Development Club",
            category = "Tech & Academic",
            description = "Focused on career readiness, communication workshops, data literacy bootcamps, and interdisciplinary student development.",
            schoolOrOffice = "NBS Seminar Hall",
            isActive = true,
            contactEmail = "nsdc@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_nes",
            acronym = "NES",
            name = "NUST Entrepreneurship Society",
            category = "Tech & Academic",
            description = "Connects student founders with mentors, startup pitch competitions, and NSTP venture building workshops.",
            schoolOrOffice = "NBS & NSTP Corridor",
            isActive = true,
            contactEmail = "nes@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_sdg",
            acronym = "SDG",
            name = "SDG Hub NUST",
            category = "Welfare & SDG",
            description = "Campus sustainability coalition executing UN Sustainable Development Goals initiatives including green campus audits and climate awareness.",
            schoolOrOffice = "C3A & Student Affairs",
            isActive = true,
            contactEmail = "sdghub@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_nac",
            acronym = "NAC",
            name = "NUST Adventure Club",
            category = "Sports & Adventure",
            description = "Organizes guided Margalla hikes, campus trail orientation, wall climbing sessions, and supervised northern Pakistan expeditions.",
            schoolOrOffice = "Sports Complex, H-12",
            isActive = true,
            contactEmail = "adventure@nust.edu.pk"
        ),
        ClubEntity(
            id = "club_sports",
            acronym = "NSS",
            name = "NUST Sports Society",
            category = "Sports & Adventure",
            description = "Coordinates inter-school tournaments, NUST Olympiad logistics, and campus league fixtures across cricket, football, basketball, and squash.",
            schoolOrOffice = "NUST Sports Complex",
            isActive = true,
            contactEmail = "sports@nust.edu.pk"
        )
    )

    val announcements: List<AnnouncementEntity> = listOf(
        AnnouncementEntity(
            id = "ann_ncsc_1",
            clubId = "club_ncsc",
            title = "Annual Winter Warmth Collection Drive",
            body = "Drop-off booths are open outside Concordia 1 and Concordia 2 for clean winter coats, blankets, and sweaters. Volunteers with approved shift slots should report 15 minutes prior.",
            publishedAt = "2026-12-02 10:30",
            eventDate = "Dec 5 – Dec 10, 2026",
            venue = "Concordia 1 & Concordia 2 Lawns",
            isPinned = true,
            actionUrl = "https://sa.nust.edu.pk"
        ),
        AnnouncementEntity(
            id = "ann_ncsc_2",
            clubId = "club_ncsc",
            title = "Campus Blood Donation Camp — Volunteer Briefing",
            body = "Mandatory orientation for all newly inducted student coordinators covering donor registration protocol and medical center liaison.",
            publishedAt = "2026-11-29 15:00",
            eventDate = "Dec 8, 2026 • 04:30 PM",
            venue = "NBS Lecture Hall 3",
            isPinned = false,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_acm_1",
            clubId = "club_acm",
            title = "NUST ICPC Regional Qualifier Practice Round",
            body = "Teams of three from all schools are invited to a timed 3-hour algorithmic problem-solving round. Bring your NUST student ID for lab check-in.",
            publishedAt = "2026-12-02 14:15",
            eventDate = "Dec 6, 2026 • 02:00 PM",
            venue = "SEECS Computing Lab 4",
            isPinned = true,
            actionUrl = "https://seecs.nust.edu.pk"
        ),
        AnnouncementEntity(
            id = "ann_acm_2",
            clubId = "club_acm",
            title = "Android Architecture & Kotlin Coroutines Workshop",
            body = "Hands-on technical session covering clean MVVM design, offline caching, and REST API integration.",
            publishedAt = "2026-11-28 18:00",
            eventDate = "Dec 11, 2026 • 05:00 PM",
            venue = "SEECS Seminar Hall",
            isPinned = false,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_ieee_1",
            clubId = "club_ieee",
            title = "Embedded Systems & PCB Design Symposium",
            body = "Open call for project demonstrations from undergraduate engineering teams. Selected exhibits receive fabrication vouchers.",
            publishedAt = "2026-12-01 11:00",
            eventDate = "Dec 12, 2026 • 10:00 AM",
            venue = "SMME Seminar Hall",
            isPinned = true,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_nds_1",
            clubId = "club_nds",
            title = "Intra-NUST Parliamentary Debate Trials",
            body = "British Parliamentary format trials open to freshmen and sophomores. Motions will be announced 15 minutes prior to each round.",
            publishedAt = "2026-12-01 16:40",
            eventDate = "Dec 7, 2026 • 04:00 PM",
            venue = "S3H Auditorium",
            isPinned = true,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_dramatics_1",
            clubId = "club_dramatics",
            title = "Winter Stage Production — Auditions & Backstage Crew",
            body = "Auditions for acting roles as well as lighting, stage management, and sound design teams are now open.",
            publishedAt = "2026-11-30 13:20",
            eventDate = "Dec 9, 2026 • 05:15 PM",
            venue = "Jinnah Auditorium Foyer",
            isPinned = true,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_nsdc_1",
            clubId = "club_nsdc",
            title = "CV Clinic & Technical Interview Readiness",
            body = "One-on-one portfolio reviews hosted with NUST alumni from Islamabad's technology and consulting sectors.",
            publishedAt = "2026-11-29 09:45",
            eventDate = "Dec 10, 2026 • 03:30 PM",
            venue = "NBS Room 204",
            isPinned = false,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_nes_1",
            clubId = "club_nes",
            title = "H-12 Student Founders Pitch Evening",
            body = "Early-stage campus teams present 5-minute product pitches to NSTP mentors and incubation leads.",
            publishedAt = "2026-12-02 09:10",
            eventDate = "Dec 14, 2026 • 04:30 PM",
            venue = "NSTP Auditorium",
            isPinned = true,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_sdg_1",
            clubId = "club_sdg",
            title = "Zero-Plastic Cafeteria Audit Volunteers",
            body = "Join our sustainability working group to map reusable packaging adoption across Concordia 1 through 4.",
            publishedAt = "2026-11-27 12:00",
            eventDate = "Dec 8, 2026 • 01:15 PM",
            venue = "Central Library Steps",
            isPinned = false,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_nac_1",
            clubId = "club_nac",
            title = "Saturday Morning NUST Campus Trail Trek",
            body = "Guided 5 km endurance walk along the internal H-12 trail. Wear trail shoes and carry water.",
            publishedAt = "2026-12-02 17:30",
            eventDate = "Dec 6, 2026 • 07:30 AM",
            venue = "Sports Complex Gate",
            isPinned = true,
            actionUrl = null
        ),
        AnnouncementEntity(
            id = "ann_sports_1",
            clubId = "club_sports",
            title = "Inter-School Football League Fixtures Released",
            body = "Group-stage kickoff schedules for SEECS, NBS, S3H, SMME, SCME, and SADA are posted. Captains must submit squad rosters 24 hours before match time.",
            publishedAt = "2026-12-01 19:00",
            eventDate = "Dec 6 – Dec 18, 2026",
            venue = "Main Football Ground, H-12",
            isPinned = true,
            actionUrl = null
        )
    )

    val marcas: List<MarcaEntity> = listOf(
        MarcaEntity(
            id = "marca_library",
            name = "NUST Central Library",
            zone = "Academic Core",
            summary = "The multi-story academic centerpiece of H-12 featuring silent reading halls, group study rooms, digital archives, and panoramic lawn views facing the Margalla foothills.",
            bestTimeToVisit = "08:30 AM – 11:00 AM for quiet reading floors",
            latitude = 33.6423,
            longitude = 72.9906,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_lake",
            name = "The NUST Lake",
            zone = "Nature & Scenic",
            summary = "A tranquil man-made water body lined with stone walkways, shaded benches, and mature greenery—one of the calmest reflective spots inside the 800-acre H-12 campus.",
            bestTimeToVisit = "04:30 PM – Sunset",
            latitude = 33.6461,
            longitude = 72.9892,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_concordia1",
            name = "Concordia 1 Pavilion",
            zone = "Student Hubs",
            summary = "The iconic circular cafeteria pavilion near NUST Headquarters and NBS lawns, anchoring campus food courts, print counters, and student gatherings.",
            bestTimeToVisit = "11:00 AM – 02:30 PM",
            latitude = 33.6428,
            longitude = 72.9885,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_nstp",
            name = "National Science & Technology Park (NSTP)",
            zone = "Academic Core",
            summary = "Pakistan's flagship university-hosted science and technology park near Gate 1, housing research labs, high-tech enterprises, and startup incubators in a striking glass complex.",
            bestTimeToVisit = "09:00 AM – 05:00 PM (Weekdays)",
            latitude = 33.6458,
            longitude = 72.9964,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_concordia2",
            name = "Concordia 2 Courtyard",
            zone = "Student Hubs",
            summary = "The energetic circular food and study-break hub linking SEECS and NBS, known for its outdoor seating tables and society campaign stalls.",
            bestTimeToVisit = "01:00 PM – 05:00 PM",
            latitude = 33.6416,
            longitude = 72.9918,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_sada",
            name = "SADA Architectural Courtyard",
            zone = "Academic Core",
            summary = "The School of Art, Design and Architecture showcases bold exposed-concrete geometry, open-air design studios, and curated student installations.",
            bestTimeToVisit = "10:00 AM – 04:00 PM",
            latitude = 33.6442,
            longitude = 72.9921,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_trail",
            name = "NUST Campus Trail",
            zone = "Nature & Scenic",
            summary = "A dedicated internal walking and hiking trail winding through H-12's natural ridge and green belt, favored for morning fitness and photography.",
            bestTimeToVisit = "06:30 AM – 09:00 AM",
            latitude = 33.6490,
            longitude = 72.9875,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_sports",
            name = "NUST Sports Complex & Grounds",
            zone = "Student Hubs",
            summary = "Full-scale athletic grounds featuring the main cricket pitch, football field, basketball and squash courts, swimming facility, and C-3 overlook.",
            bestTimeToVisit = "04:00 PM – 08:00 PM",
            latitude = 33.6401,
            longitude = 72.9862,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        ),
        MarcaEntity(
            id = "marca_masjid",
            name = "NUST Central Campus Masjid",
            zone = "Academic Core",
            summary = "The serene architectural mosque at the spiritual heart of H-12, blending clean contemporary lines with traditional arches and peaceful courtyards.",
            bestTimeToVisit = "Open daily • Peaceful after Asr",
            latitude = 33.6435,
            longitude = 72.9868,
            primaryImageKey = "",
            galleryImageKeysCsv = ""
        )
    )

    val departments: List<DepartmentEntity> = listOf(
        DepartmentEntity(
            id = "dept_smme",
            shortCode = "SMME",
            name = "School of Mechanical & Manufacturing Engineering",
            heroBadge = "EST. 2008 • NUST H-12 ISLAMABAD",
            heroTitle = "Welcome to NUST Universe",
            bannerImageKey = "",
            statsJson = """[{"value":"2008","label":"Founded"},{"value":"4","label":"Departments"},{"value":"H-12","label":"East Wing"}]""",
            storyTitle = "The Story of SMME",
            storySubtitle = "Heritage, Innovation & Life at NUST H-12",
            sectionsJson = """[
                {"heading":"Origins & Founding Vision (2008)","body":"Established in 2008 at the heart of the National University of Sciences and Technology's flagship H-12 campus in Islamabad, the School of Mechanical and Manufacturing Engineering (SMME) was founded to elevate Pakistan's engineering landscape through precision manufacturing, mechanical design, and applied research. From its earliest cohorts, SMME combined rigorous theoretical mechanics with intensive hands-on workshop training."},
                {"heading":"Interdisciplinary Growth & Frontier Labs","body":"Over the years, SMME evolved well beyond classical mechanical engineering into a multidisciplinary powerhouse. Today, it houses four vibrant academic streams: Mechanical Engineering (ME), Design & Manufacturing Engineering (DME), Robotics & Intelligent Machine Engineering (RIME), and Biomedical Engineering & Sciences (BMES). Its specialized CNC manufacturing halls, robotics arenas, thermo-fluids rigs, and rapid-prototyping labs regularly collaborate with national aerospace, defense, automotive, and healthcare industries."},
                {"heading":"Engineering Grit & Campus Culture","body":"Situated along the scenic eastern corridor of H-12—right beside Concordia 4 and the iconic starting stop of the Green-1 shuttle loop—SMME is celebrated for its unmistakable workshop culture and competitive student teams. From building custom race cars for international Formula Student circuits to engineering autonomous drones and smart prosthetics, SMME students turn late nights in the labs and chai breaks under the Margalla Hills into real-world breakthroughs."}
            ]"""
        )
    )
}

