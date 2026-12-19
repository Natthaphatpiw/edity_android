// Generated from the web repo by scripts/build-app-models.mjs. Do not edit by hand.

package com.edity.app.core.generated

/** Thai words for the values the server sends, in the order the website shows them. */
object Labels {
    val campaignGoals: Map<String, String> = linkedMapOf(
        "organic" to "รีวิวลงช่องครีเอเตอร์",
        "ugc_ads" to "คลิปไว้ยิงแอด",
        "affiliate" to "ปักตะกร้า แบ่งค่าคอม",
        "barter" to "ส่งสินค้าแลกรีวิว",
    )
    val campaignMemberStatus: Map<String, String> = linkedMapOf(
        "invited" to "รอตอบรับ",
        "declined" to "ไม่สะดวกรับ",
        "applied" to "พร้อมรับงาน",
        "selected" to "จ้างแล้ว",
        "shipped" to "ส่งสินค้าแล้ว",
        "draft_submitted" to "รอตรวจร่าง",
        "approved" to "อนุมัติแล้ว",
        "posted" to "โพสต์แล้ว",
        "completed" to "ปิดงาน",
    )
    val contentStyles: Map<String, String> = linkedMapOf(
        "honest" to "รีวิวตรง ๆ",
        "funny" to "ตลก",
        "story" to "เล่าเรื่อง",
        "howto" to "สอนใช้ ทีละขั้น",
        "aesthetic" to "ภาพสวย มินิมอล",
        "unbox" to "แกะกล่อง",
        "voiceover" to "พากย์เสียง ไม่ออกหน้า",
        "daily" to "ชีวิตประจำวัน",
        "live" to "ไลฟ์ขายของ",
        "beforeafter" to "ก่อน-หลังใช้",
    )
    val crmStages: Map<String, String> = linkedMapOf(
        "lead" to "ทักมา/สนใจ",
        "quoted" to "ส่งเรตการ์ด",
        "waiting_sample" to "รอสินค้าตัวอย่าง",
        "producing" to "กำลังถ่าย/ตัด",
        "draft_sent" to "ส่งร่างแล้ว",
        "waiting_pay" to "รอโอนเงิน",
        "done" to "จบงาน",
    )
    val dealTypes: Map<String, String> = linkedMapOf(
        "paid" to "ค่าจ้างต่อชิ้น",
        "affiliate" to "ค่าคอมมิชชัน",
        "barter" to "สินค้าแลกรีวิว",
        "retainer" to "จ้างรายเดือน",
    )
    val employerKinds: Map<String, String> = linkedMapOf(
        "shop" to "ร้านค้าออนไลน์",
        "brand" to "แบรนด์",
        "agency" to "เอเจนซี",
        "person" to "บุคคลทั่วไป",
    )
    val marketCategories: Map<String, String> = linkedMapOf(
        "beauty" to "บิวตี้/สกินแคร์",
        "fashion" to "แฟชั่น",
        "food" to "อาหาร/คาเฟ่",
        "travel" to "ท่องเที่ยว/ที่พัก",
        "mom" to "แม่และเด็ก",
        "pet" to "สัตว์เลี้ยง",
        "tech" to "ไอที/แกดเจ็ต",
        "home" to "บ้านและของใช้",
        "health" to "สุขภาพ/ฟิตเนส",
        "ugc" to "UGC ไม่ลงช่อง",
        "live" to "ไลฟ์ขายของ",
    )
    val paymentKinds: Map<String, String> = linkedMapOf(
        "credits" to "เติมเครดิต",
        "pro_plan" to "แพ็กเกจ Pro",
        "employer_pro" to "Employer Pro",
        "agency_plan" to "Agency",
        "ugc_pack" to "แพ็กคลิป UGC",
        "style_pack" to "Style Pack",
        "order" to "ค่าจ้างงาน",
        "campaign" to "ค่าจ้างทั้งแคมเปญ",
        "job_featured" to "ดันประกาศงาน",
        "profile_boost" to "ดันโปรไฟล์",
    )
    val plannerStatus: Map<String, String> = linkedMapOf(
        "idea" to "ไอเดีย",
        "script" to "เขียนสคริปต์",
        "shoot" to "ถ่าย",
        "edit" to "ตัดต่อ",
        "ready" to "รอโพสต์",
        "posted" to "โพสต์แล้ว",
    )
    val platforms: Map<String, String> = linkedMapOf(
        "tiktok" to "TikTok",
        "instagram" to "Instagram",
        "youtube" to "YouTube",
        "facebook" to "Facebook",
        "lemon8" to "Lemon8",
        "shopee" to "Shopee Video",
        "x" to "X",
    )
    val removedNotes: Map<String, String> = linkedMapOf(
        "message" to "ทีม Edity นำข้อความนี้ออกแล้ว มีแค่คุณที่ยังเห็น",
        "job" to "ทีม Edity นำประกาศนี้ออกแล้ว มีแค่คุณที่ยังเห็น และจ้างจากประกาศนี้ไม่ได้ งานที่จ่ายเงินแล้วทำต่อได้ตามเดิม",
        "service" to "ทีม Edity นำบริการนี้ออกแล้ว มีแค่คุณที่ยังเห็น แก้ไขหรือเปิดขายไม่ได้ งานที่จ่ายเงินแล้วทำต่อได้ตามเดิม",
        "review" to "ทีม Edity นำรีวิวนี้ออกแล้ว มีแค่คุณที่ยังเห็น",
        "template" to "ทีม Edity นำเทมเพลตนี้ออกแล้ว มีแค่คุณที่ยังเห็น แก้ไขหรือเผยแพร่ไม่ได้",
        "style_pack" to "ทีม Edity นำ Style Pack นี้ออกแล้ว มีแค่คุณที่ยังเห็น แก้ไขหรือเปิดขายไม่ได้ คนที่มีอยู่แล้วใช้ต่อได้",
    )
    val reportOutcomes: Map<String, String> = linkedMapOf(
        "action_taken" to "ผิดกฎ จัดการแล้ว",
        "no_action" to "ไม่พบว่าผิดกฎ",
    )
    val reportReasons: Map<String, String> = linkedMapOf(
        "scam" to "หลอกลวง หรือชวนโอนเงินนอก Edity",
        "harassment" to "คุกคาม ดูหมิ่น หรือข่มขู่",
        "sexual" to "เนื้อหาทางเพศ",
        "danger" to "รุนแรง อันตราย หรือผิดกฎหมาย",
        "fake" to "แอบอ้าง หรือให้ข้อมูลเท็จ",
        "copyright" to "ใช้ผลงานคนอื่นโดยไม่ได้รับอนุญาต",
        "spam" to "สแปม หรือโพสต์ซ้ำ ๆ",
        "other" to "เรื่องอื่น",
    )
    val reportTargets: Map<String, String> = linkedMapOf(
        "user" to "ผู้ใช้",
        "message" to "ข้อความในแชต",
        "job" to "ประกาศงาน",
        "service" to "บริการ",
        "review" to "รีวิว",
        "template" to "เทมเพลต",
        "style_pack" to "Style Pack",
    )
    val reviewTags: Map<String, String> = linkedMapOf(
        "caption" to "แก้ข้อความ/ซับ",
        "pace" to "ตัดให้ไวขึ้น",
        "music" to "ลดเสียงเพลง",
        "fda" to "แก้คำเสี่ยง อย.",
        "visual" to "ปรับภาพ/สินค้า",
        "hook" to "ปรับ Hook เปิด",
    )
    val sourceRemoved: Map<String, String> = linkedMapOf(
        "service" to "ไปต่อไม่ได้เพราะทีม Edity นำบริการนี้ออกแล้ว ยกเลิกออเดอร์นี้ได้",
        "job" to "ไปต่อไม่ได้เพราะทีม Edity นำประกาศงานนี้ออกแล้ว ยกเลิกออเดอร์นี้ได้",
    )
    val imageLooks: Map<String, String> = linkedMapOf(
        "photo-cutout" to "ภาพถ่ายจริงแบบไดคัท พื้นหลังโปร่ง เหมือนสติกเกอร์ตัดขอบ",
        "realistic" to "ภาพสมจริงเต็มกรอบ",
        "cartoon" to "การ์ตูนลายเส้นสดใส",
        "painting" to "ภาพวาดสีน้ำ / สีไม้",
        "3d" to "3D น่ารัก แบบของเล่น",
        "flat-icon" to "ไอคอนแบนเรียบง่าย",
    )
    val imageStudioStyles: Map<String, String> = linkedMapOf(
        "editorial-photo" to "ภาพถ่าย Editorial คลีน",
        "mood-scene" to "ภาพบุคคล / ฟีลลิ่ง / ฉาก",
        "product-cutout" to "ไดคัทพื้นหลังโปร่ง",
        "cute-sticker" to "ภาพวาดน่ารัก (ไดคัท)",
        "3d-clean" to "3D คลีน (ไดคัท)",
        "watercolor" to "สีน้ำละมุน",
    )
    val imageStudioStylesDesc: Map<String, String> = linkedMapOf(
        "editorial-photo" to "ภาพถ่ายสมจริง แสงธรรมชาติ โทนมินิมอลเหมือนภาพ Pinterest / นิตยสาร",
        "mood-scene" to "ภาพคน ฉาก หรือบรรยากาศตามที่เล่าในคลิป เช่น หนุ่มเสื้อลินินริมทะเล",
        "product-cutout" to "วัตถุ ส่วนผสม หรือโน้ตกลิ่นถ่ายสตูดิโอชัด พื้นหลังโปร่งพร้อมแปะบนคลิป",
        "cute-sticker" to "ลายเส้นสะอาดน่ารัก สไตล์สติกเกอร์ครีเอเตอร์ พื้นหลังโปร่ง",
        "3d-clean" to "โมเดล 3D เงาสวยสไตล์มินิมอล พื้นหลังโปร่ง",
        "watercolor" to "ภาพวาดสีน้ำโทนอุ่นนุ่มนวล เหมาะคลิปรีวิวบิวตี้/Lemon8",
    )
    val imageStudioStylesLook: Map<String, String> = linkedMapOf(
        "editorial-photo" to "realistic",
        "mood-scene" to "realistic",
        "product-cutout" to "photo-cutout",
        "cute-sticker" to "cartoon",
        "3d-clean" to "3d",
        "watercolor" to "painting",
    )
    val lookNames: Map<String, String> = linkedMapOf(
        "photo-cutout" to "ภาพจริงไดคัท",
        "realistic" to "ภาพถ่ายเต็มกรอบ",
        "cartoon" to "การ์ตูน",
        "painting" to "ภาพวาดสีน้ำ",
        "3d" to "3D น่ารัก",
        "flat-icon" to "ไอคอนแบน",
    )
    val stylePresets: Map<String, String> = linkedMapOf(
        "kol-review" to "รีวิว/ป้ายยาสไตล์ KOL มือโปร — การ์ดชื่อสินค้า 3 ชั้นด้านบน (เลข+แบรนด์+รุ่น), โน้ตสั้นไร้กล่องด้านล่าง (*เนื้อบางเบา* / #ซ้ำแน่นอน), ฮุกเหลืองอุ่น, เสียงพูดชัดนำ เอฟเฟกต์คมเฉพาะจังหวะสำคัญ",
        "beauty-glam" to "บิวตี้/น้ำหอมคลีน Editorial — ตัวหนังสือขาวบางสะอาด เงานุ่ม ไร้กล่อง ไร้ขอบหนา แค่หัวเรื่องและป้ายชื่อแบรนด์/สีแบบไม่บังหน้า เสียงจริงคมชัด ลื่นหู",
        "teen-fast" to "วัยรุ่นจังหวะสนุก — ตัดช่วงเงียบกระชับกำลังดี ฮุกเหลืองคม คำเน้นสั้นเด้งจังหวะมุก ซูมเน้นช็อตเด็ด เอฟเฟกต์พอสนุก",
        "tiktok-shop" to "ขายของ TikTok Shop — ฮุกชัดใน 3 วิแรก หัวข้อสินค้า ป้ายราคา ปุ่ม CTA กดตะกร้า ตรวจคำเคลม อย./TikTok Shop",
        "honest-review" to "รีวิวจริงใจ/ลิสต์รันข้อ — ตัดเฉพาะเดดแอร์ยาว เก็บจังหวะเล่าเรื่องธรรมชาติ ลิสต์รันข้อหรือโน้ตสะอาด ฟังสบายไม่ยัดเอฟเฟกต์",
        "lemon8-minimal" to "มินิมอล Lemon8 — 3:4 ฟอนต์สะอาดบางหรือลายมือ เงานุ่มไร้กล่อง ไม่มีเสียงเอฟเฟกต์รก โทนภาพนุ่มนวล",
        "custom" to "กำหนดเองตามคำสั่ง",
    )
    val templateCategories: Map<String, String> = linkedMapOf(
        "perfume" to "น้ำหอม",
        "skincare" to "สกินแคร์",
        "beauty" to "เมคอัพ",
        "supplement" to "อาหารเสริม",
        "food" to "อาหาร/เครื่องดื่ม",
        "fashion" to "แฟชั่น",
        "home" to "ของใช้ในบ้าน",
        "gadget" to "แกดเจ็ต",
        "shop" to "โปร/ลดราคา",
        "review" to "รีวิวทั่วไป",
        "tutorial" to "สอน/ทีละขั้น",
        "vlog" to "วล็อก",
        "travel" to "ท่องเที่ยว",
        "meme" to "มีม/ตลก",
    )
    val actionLabel: Map<String, String> = linkedMapOf(
        "pay" to "ชำระเงินเข้า Safe Pay",
        "submit_draft" to "ส่งร่างให้ตรวจ",
        "request_revision" to "ขอแก้ร่าง",
        "approve_draft" to "อนุมัติร่าง",
        "submit_post" to "แนบลิงก์โพสต์",
        "confirm_post" to "ยืนยันโพสต์และปล่อยเงิน",
        "cancel" to "ยกเลิกออเดอร์",
        "dispute" to "แจ้งปัญหา",
        "set_tracking" to "บันทึกเลขพัสดุ",
        "confirm_received" to "ยืนยันรับสินค้าแล้ว",
        "submit_spark_code" to "ส่งรหัส Spark Ads",
        "handoff_project" to "ส่งไฟล์โปรเจกต์ Edity",
        "accept_terms" to "ตกลงเงื่อนไขงาน",
    )
    val availability: Map<String, String> = linkedMapOf(
        "open" to "รับงานอยู่",
        "limited" to "รับได้อีกไม่กี่งาน",
        "closed" to "ปิดรับงานชั่วคราว",
    )
    val availabilityMark: Map<String, String> = linkedMapOf(
        "open" to "tick",
        "limited" to "now",
        "closed" to "strike",
    )
    val captionMode: Map<String, String> = linkedMapOf(
        "selective-focus" to "ขึ้นเฉพาะคำสำคัญ",
        "full-punchy" to "ซับทุกประโยค จังหวะเร็ว",
        "full-clean" to "ซับเต็ม เรียบ",
        "none" to "ไม่มีซับ",
    )
    val jobGoal: Map<String, String> = linkedMapOf(
        "organic" to "รีวิวลงช่องครีเอเตอร์",
        "ugc_ads" to "คลิปไว้ยิงแอด",
        "affiliate" to "ปักตะกร้า แบ่งค่าคอม",
        "barter" to "ส่งสินค้าแลกรีวิว",
    )
    val jobGoalSub: Map<String, String> = linkedMapOf(
        "organic" to "ครีเอเตอร์ลงคลิปในช่องของตัวเอง",
        "ugc_ads" to "แบรนด์ได้ไฟล์คลิปไปใช้เอง ครีเอเตอร์ไม่ต้องลงโพสต์",
        "affiliate" to "ครีเอเตอร์ได้ค่าคอมจากยอดขาย จะมีค่าจ้างเพิ่มด้วยหรือไม่ก็ได้",
        "barter" to "ให้สินค้าแทนค่าจ้าง",
    )
    val levelLabel: Map<String, String> = linkedMapOf(
        "new" to "ครีเอเตอร์ใหม่",
        "rising" to "กำลังมาแรง",
        "pro" to "มือโปร",
    )
    val musicMode: Map<String, String> = linkedMapOf(
        "none" to "ไม่ใส่เพลง",
        "subtle-bed" to "เพลงเบา ๆ หลังเสียงพูด",
        "upbeat" to "เพลงจังหวะสนุก",
    )
    val orderStatus: Map<String, String> = linkedMapOf(
        "awaiting_payment" to "รอชำระเงิน",
        "in_progress" to "กำลังทำงาน",
        "draft_submitted" to "ส่งร่างแล้ว รอตรวจ",
        "revision_requested" to "ขอแก้ร่าง",
        "draft_approved" to "อนุมัติร่างแล้ว รอโพสต์",
        "posted" to "โพสต์แล้ว รอยืนยัน",
        "completed" to "เสร็จสิ้น",
        "cancelled" to "ยกเลิก",
        "disputed" to "แจ้งปัญหา",
        "refunded" to "คืนเงินแล้ว",
    )
    val orderStatusMark: Map<String, String> = linkedMapOf(
        "awaiting_payment" to "wait",
        "in_progress" to "now",
        "draft_submitted" to "now",
        "revision_requested" to "now",
        "draft_approved" to "now",
        "posted" to "now",
        "completed" to "tick",
        "cancelled" to "strike",
        "disputed" to "strike",
        "refunded" to "strike",
    )
    val orderStatusHint: Map<String, String> = linkedMapOf(
        "awaiting_payment" to "ชำระเข้า Safe Pay แล้วครีเอเตอร์จึงเริ่มงาน",
        "in_progress" to "ครีเอเตอร์กำลังถ่ายและตัด",
        "draft_submitted" to "แบรนด์ตรวจร่าง อนุมัติหรือขอแก้",
        "revision_requested" to "ครีเอเตอร์แก้ตามที่ขอแล้วส่งใหม่",
        "draft_approved" to "ครีเอเตอร์ลงโพสต์จริงแล้วแนบลิงก์",
        "posted" to "แบรนด์ยืนยันโพสต์ แล้ว Safe Pay ปล่อยเงิน",
        "completed" to "ปล่อยเงินให้ครีเอเตอร์แล้ว",
        "cancelled" to "",
        "disputed" to "ทีม Edity กำลังตรวจสอบ",
        "refunded" to "",
    )
    val pacing: Map<String, String> = linkedMapOf(
        "jump-tight" to "ตัดถี่ ไม่เว้นช่วง",
        "natural" to "จังหวะธรรมชาติ",
        "montage" to "ตัดแบบมอนทาจ",
    )
    val payStatus: Map<String, String> = linkedMapOf(
        "none" to "ไม่มีค่าตอบแทน",
        "waiting" to "รอรับเงิน",
        "paid" to "ได้รับแล้ว",
    )
    val plannerKind: Map<String, String> = linkedMapOf(
        "content" to "คลิปของตัวเอง",
        "job" to "งานจ้าง",
        "income" to "รายรับ",
    )
    val profileField: Map<String, String> = linkedMapOf(
        "name" to "ชื่อที่ใช้ในวงการ",
        "bio" to "แนะนำตัว (อย่างน้อย 40 ตัวอักษร)",
        "categories" to "หมวดที่ทำ",
        "platforms" to "ช่องทางที่ลงงาน",
    )
    val serviceStatus: Map<String, String> = linkedMapOf(
        "published" to "เปิดขายอยู่",
        "paused" to "ปิดการขายชั่วคราว",
        "draft" to "ฉบับร่าง",
    )
    val serviceStatusMark: Map<String, String> = linkedMapOf(
        "published" to "tick",
        "paused" to "strike",
        "draft" to "wait",
    )
    val animationLabels: Map<String, String> = linkedMapOf(
        "none" to "ไม่มี",
        "fade" to "เฟด",
        "pop" to "ป๊อป",
        "elastic" to "ยืดหยุ่นเด้ง",
        "scale-bounce" to "ขยายเด้งใหญ่",
        "bounce" to "เด้งสปริง",
        "stamp" to "ปั๊มกระแทก",
        "letter-pop" to "เด้งทีละตัว",
        "word-pop" to "เด้งทีละคำ",
        "wave" to "คลื่นทีละตัว",
        "typewriter" to "พิมพ์ทีละตัว",
        "tracking-in" to "บีบช่องไฟหรู",
        "rise-blur" to "ลอยชัดขึ้น",
        "blur-in" to "ชัดขึ้นจากเบลอ",
        "slide-up" to "สไลด์ขึ้น",
        "slide-down" to "สไลด์ลง",
        "slide-left" to "สไลด์ซ้าย",
        "slide-right" to "สไลด์ขวา",
        "zoom-in" to "ซูมเข้า",
        "zoom-out" to "ซูมออก",
        "wipe" to "ปาดเข้า",
        "split-in" to "แยกกลางเข้า",
        "flip-in" to "พลิกขึ้น",
        "swing" to "แกว่งเข้า",
        "drop" to "ตกลงมา",
        "glitch-in" to "กลิตช์เข้า",
        "shake-in" to "สั่นกระตุกเข้า",
    )
    val effectLabels: Map<String, String> = linkedMapOf(
        "flash" to "แฟลช",
        "shake" to "สั่น",
        "zoom-pulse" to "ซูมเต้น",
        "vignette" to "ขอบมืด",
        "blur" to "เบลอ",
        "black-white" to "ขาวดำ",
        "glow" to "เรืองแสงนุ่ม",
    )
    val filterPresets: Map<String, String> = linkedMapOf(
        "none" to "ปกติ",
        "bright" to "สว่างใส",
        "warm" to "อุ่น",
        "cool" to "เย็น",
        "vivid" to "สีสด",
        "pastel" to "พาสเทล",
        "vintage" to "วินเทจ",
        "mono" to "ขาวดำ",
        "cinematic" to "ซีเนมาติก",
    )
    val filterPresetsDesc: Map<String, String> = linkedMapOf(
        "none" to "ไม่ปรับสี",
        "bright" to "สว่าง ใส ผิวดูดี เหมาะบิวตี้/สกินแคร์",
        "warm" to "โทนอุ่น ละมุน อาหาร คาเฟ่ น้ำหอม",
        "cool" to "โทนเย็น เทค แกดเจ็ต สดชื่น",
        "vivid" to "สีจัด ป๊อป วัยรุ่น ขายของ",
        "pastel" to "นุ่ม จาง Lemon8 มินิมอล",
        "vintage" to "ฟิล์มเก่า อบอุ่น",
        "mono" to "ขาวดำ ดราม่า",
        "cinematic" to "คอนทราสต์ลึก หรูหรา พรีเมียม",
    )
    val frameLabels: Map<String, String> = linkedMapOf(
        "none" to "ไม่มีกรอบ",
        "rounded" to "มุมโค้งมน (PiP)",
        "outline" to "ขอบขาวไดคัท",
        "shadow" to "เงานุ่ม",
        "torn" to "กระดาษฉีก",
        "circle" to "วงกลม",
        "polaroid" to "โพลารอยด์",
    )
    val legacyPresets: Map<String, String> = linkedMapOf(
        "caption-classic" to "caption-kol-clean",
        "caption-bold-yellow" to "caption-punchy",
        "title-luxury" to "editorial-title",
        "title-pastel" to "title-tiktok",
        "title-lime" to "kol-hook-yellow",
        "product-header" to "kol-card",
        "product-luxury" to "editorial-tag",
        "badge-note" to "kol-note",
    )
    val motionLabels: Map<String, String> = linkedMapOf(
        "none" to "นิ่ง",
        "float" to "ลอยขึ้นลง",
        "sway" to "โยกซ้ายขวา",
        "pulse" to "ตุ้บ ๆ",
        "heartbeat" to "เต้นเป็นจังหวะ",
        "wiggle" to "ดุ๊กดิ๊ก",
        "jitter" to "สั่นมือวาด",
        "spin" to "หมุนช้า ๆ",
    )
    val textPresets: Map<String, String> = linkedMapOf(
        "caption-kol-clean" to "ซับขาวขอบบาง",
        "caption-minimal" to "ซับมินิมอลไร้ขอบ",
        "caption-punchy" to "ซับสั้นจังหวะเร็ว",
        "caption-box" to "ซับบนแถบโปร่ง",
        "title-tiktok" to "หัวข้อขาวหนา",
        "editorial-title" to "หัวข้อมีเชิงคลีน",
        "kol-hook-yellow" to "คำเน้นสีเหลือง",
        "title-handwrite" to "ลายมือนุ่มนวล",
        "kol-card" to "ป้ายชื่อสินค้า 3 ชั้น",
        "editorial-tag" to "ป้ายชื่อสินค้ามินิมอล",
        "kol-note" to "โน้ตสั้นล่างจอ",
        "kol-aside" to "โน้ตแซวลายมือ",
        "kol-list" to "ลิสต์รันข้อสะสม",
        "corner-tag" to "ป้ายเล็กค้างทั้งคลิป",
        "keyword-pop" to "คำเน้นสั้นขาว",
        "verdict-yes" to "คำตัดสิน: ซ้ำ/ผ่าน",
        "verdict-no" to "คำตัดสิน: ไม่ซ้ำ/เตือน",
        "label-chip" to "ป้ายเล็กสีขาว",
        "price-tag" to "ป้ายราคา",
        "cta-basket" to "ปุ่มกดตะกร้า",
    )
    val textPresetsRole: Map<String, String> = linkedMapOf(
        "caption-kol-clean" to "caption",
        "caption-minimal" to "caption",
        "caption-punchy" to "caption",
        "caption-box" to "caption",
        "title-tiktok" to "title",
        "editorial-title" to "title",
        "kol-hook-yellow" to "title",
        "title-handwrite" to "title",
        "kol-card" to "label",
        "editorial-tag" to "label",
        "kol-note" to "label",
        "kol-aside" to "label",
        "kol-list" to "label",
        "corner-tag" to "label",
        "keyword-pop" to "label",
        "verdict-yes" to "label",
        "verdict-no" to "label",
        "label-chip" to "label",
        "price-tag" to "price",
        "cta-basket" to "cta",
    )
    val textPresetsDesc: Map<String, String> = linkedMapOf(
        "caption-kol-clean" to "ซับขาวขอบบาง มีเงานุ่ม อ่านง่าย ไม่รกจอ แบบมือตัดต่อ KOL ไทย",
        "caption-minimal" to "ตัวขาวบาง ไม่มีขอบ มีแค่เงานุ่ม เหมาะคลิปบิวตี้คลีนและ Lemon8",
        "caption-punchy" to "ซับคำสั้น ตัวหนาขอบคม เน้นคำสำคัญสีเหลือง เหมาะคลิปสนุกและขายของ",
        "caption-box" to "ตัวขาวบนแถบดำโปร่ง ใช้เมื่อฉากหลังสว่างหรือลายตาจนอ่านยาก",
        "title-tiktok" to "ตัวขาวหนาขอบเข้มบาง ไม่มีกล่อง อ่านทันทีใน 3 วิแรก เช่น 'เปิดกรุคุชชั่น'",
        "editorial-title" to "ฟอนต์มีเชิงสีขาว เงานุ่ม ไม่มีกล่องและขอบ เหมาะบิวตี้ น้ำหอม และงานดูแพง เช่น 'Lip combo'",
        "kol-hook-yellow" to "ตัวเหลืองอุ่นขอบดำบาง ใช้กับคำเน้นหรือมุกสั้น 1 ถึง 3 คำ เช่น 'นะคะ' 'โคตรแพง'",
        "title-handwrite" to "ฟอนต์ลายมือสีครีม เงานุ่ม ไม่มีกล่อง เหมาะโน้ตน่ารักและ Lemon8",
        "kol-card" to "ขึ้นด้านบนตอนเปิดตัวสินค้าแต่ละชิ้น: แบรนด์ / *หมวด* สีเหลือง / ชื่อรุ่นและเบอร์สี เช่น 'ชื่อแบรนด์\\n*บลัชออน*\\nชื่อรุ่น #เบอร์สี' ใส่เลขลำดับหน้าแบรนด์เฉพาะคลิปที่มีหลายชิ้น",
        "editorial-tag" to "ชื่อแบรนด์และรุ่นตัวขาวบาง เงานุ่ม ไม่มีขอบและกล่อง วางมุมบนซ้ายหรือขวา หรือข้างสินค้า",
        "kol-note" to "คำสรุปสั้น 2 ถึง 6 คำ ไม่มีกล่อง สีตามรูปคำ: ปกติขาว '#ไม่กวนเมคอัพ' ชมพู '*ควรมี*' '(จะหมดละ)' เหลือง",
        "kol-aside" to "ลายมือเหลืองเอียงนิด ๆ เหมือนเจ้าของคลิปเขียนแซวเอง ใช้กับมุกหรือคำบ่นสั้น เช่น 'หมดเกลี้ยงจ้าา' '(ตุนไว้แล้วด้วย)'",
        "kol-list" to "รายการเลขข้อเรียงลงมา เพิ่มทีละข้อเมื่อพูดถึงชิ้นใหม่ เช่น '1.ดินสอลบขอบปาก\\n2.คอลเลคเตอร์สีสว่าง'",
        "corner-tag" to "ข้อความเล็กค้างตลอดคลิป เช่น '#No sponsor' '[fav] [no sponsor]' หรือชื่อผู้พูดสองคน",
        "keyword-pop" to "คำสั้น 1 ถึง 3 คำเน้นจังหวะ เช่น 'เริ่ด!!!' 'หอมสะอาด' ตัวขาวขอบบางคม ไม่มีกล่อง",
        "verdict-yes" to "คำตัดสินสั้นชัดโทนชมพู เช่น 'ซ้ำแน่นอน' 'ผ่าน!'",
        "verdict-no" to "คำตัดสินสั้นชัดสีเหลืองครีม เช่น 'ไม่ซ้ำ' 'ข้ามก่อน'",
        "label-chip" to "ป้ายเล็กพื้นขาว เช่น 'ก่อนใช้' 'หลังใช้'",
        "price-tag" to "ป้ายราคาแดง อ่านง่าย สำหรับคลิปขายของ TikTok Shop",
        "cta-basket" to "ปุ่มโทนเหลืองอุ่น ชวนกดตะกร้าท้ายคลิปขายของ",
    )
    val transitionLabels: Map<String, String> = linkedMapOf(
        "none" to "ตัดตรง",
        "fade" to "ละลาย",
        "flash" to "แฟลชขาว",
        "zoom" to "ซูมเข้า",
        "slide-left" to "ดันไปซ้าย",
        "slide-up" to "ดันขึ้น",
        "whip" to "วิปแพน",
        "blur" to "เบลอ",
        "dip-black" to "จางดำ",
        "dip-white" to "จางขาว",
        "slide-right" to "ดันไปขวา",
        "slide-down" to "ดันลง",
        "zoom-out" to "ซูมออก",
        "spin" to "หมุน",
        "wipe-left" to "ปาดไปซ้าย",
        "wipe-right" to "ปาดไปขวา",
        "wipe-up" to "ปาดขึ้น",
        "wipe-down" to "ปาดลง",
        "circle" to "วงกลมเปิด",
        "shake" to "สั่นกระแทก",
    )
    val fontMeta: Map<String, String> = linkedMapOf(
        "noto-sans-thai" to "Noto Sans Thai",
        "kanit" to "Kanit",
        "prompt" to "Prompt",
        "mitr" to "Mitr",
        "itim" to "Itim",
        "sriracha" to "Sriracha",
        "chakra-petch" to "Chakra Petch",
        "pridi" to "Pridi",
    )
    val fontMetaMood: Map<String, String> = linkedMapOf(
        "noto-sans-thai" to "อ่านง่าย กลาง ๆ ใช้กับซับได้ทุกแนว",
        "kanit" to "หนา ชัด วัยรุ่น เฮดไลน์ TikTok",
        "prompt" to "โมเดิร์น สะอาด รีวิวสินค้า",
        "mitr" to "กลมมน เป็นมิตร น่ารัก",
        "itim" to "ลายมือน่ารัก Lemon8 พาสเทล",
        "sriracha" to "ลายมือสนุก ขี้เล่น",
        "chakra-petch" to "เทค เกมมิ่ง แกดเจ็ต",
        "pridi" to "หรูหรา มีเชิง น้ำหอม/แบรนด์พรีเมียม",
    )
}
