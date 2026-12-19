// Generated from the web repo by scripts/build-app-models.mjs. Do not edit by hand.
@file:Suppress("unused", "SpellCheckingInspection")

package com.edity.app.core.generated

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

/** one of [AgeGroups], or a newer value this version does not know */
typealias AgeGroup = String

object AgeGroups {
    const val N13_17 = "13-17"
    const val N18_24 = "18-24"
    const val N25_34 = "25-34"
    const val N35_44 = "35-44"
    const val N45_ = "45+"
    val all = listOf("13-17", "18-24", "25-34", "35-44", "45+")
}

/** one of [AiProviders], or a newer value this version does not know */
typealias AiProvider = String

object AiProviders {
    const val GEMINI = "gemini"
    const val OPENAI = "openai"
    val all = listOf("gemini", "openai")
}

/** one of [AITiers], or a newer value this version does not know */
typealias AITier = String

object AITiers {
    const val PRO = "pro"
    const val BALANCED = "balanced"
    val all = listOf("pro", "balanced")
}

/** one of [AnimationTypes], or a newer value this version does not know */
typealias AnimationType = String

object AnimationTypes {
    const val NONE = "none"
    const val FADE = "fade"
    const val POP = "pop"
    const val LETTER_POP = "letter-pop"
    const val WORD_POP = "word-pop"
    const val WAVE = "wave"
    const val ELASTIC = "elastic"
    const val STAMP = "stamp"
    const val SCALE_BOUNCE = "scale-bounce"
    const val TRACKING_IN = "tracking-in"
    const val RISE_BLUR = "rise-blur"
    const val BLUR_IN = "blur-in"
    const val TYPEWRITER = "typewriter"
    const val SLIDE_UP = "slide-up"
    const val SLIDE_DOWN = "slide-down"
    const val SLIDE_LEFT = "slide-left"
    const val SLIDE_RIGHT = "slide-right"
    const val ZOOM_IN = "zoom-in"
    const val ZOOM_OUT = "zoom-out"
    const val BOUNCE = "bounce"
    const val WIPE = "wipe"
    const val SPLIT_IN = "split-in"
    const val FLIP_IN = "flip-in"
    const val SWING = "swing"
    const val DROP = "drop"
    const val GLITCH_IN = "glitch-in"
    const val SHAKE_IN = "shake-in"
    val all = listOf("none", "fade", "pop", "letter-pop", "word-pop", "wave", "elastic", "stamp", "scale-bounce", "tracking-in", "rise-blur", "blur-in", "typewriter", "slide-up", "slide-down", "slide-left", "slide-right", "zoom-in", "zoom-out", "bounce", "wipe", "split-in", "flip-in", "swing", "drop", "glitch-in", "shake-in")
}

/** one of [AspectRatios], or a newer value this version does not know */
typealias AspectRatio = String

object AspectRatios {
    const val N1_1 = "1:1"
    const val N3_4 = "3:4"
    const val N9_16 = "9:16"
    const val N4_5 = "4:5"
    const val N16_9 = "16:9"
    val all = listOf("1:1", "3:4", "9:16", "4:5", "16:9")
}

/** one of [BlendModes], or a newer value this version does not know */
typealias BlendMode = String

object BlendModes {
    const val OVERLAY = "overlay"
    const val NORMAL = "normal"
    const val SCREEN = "screen"
    const val MULTIPLY = "multiply"
    const val SOFT_LIGHT = "soft-light"
    const val HARD_LIGHT = "hard-light"
    const val LIGHTEN = "lighten"
    const val DARKEN = "darken"
    const val DIFFERENCE = "difference"
    val all = listOf("overlay", "normal", "screen", "multiply", "soft-light", "hard-light", "lighten", "darken", "difference")
}

/** one of [CampaignGoals], or a newer value this version does not know */
typealias CampaignGoal = String

object CampaignGoals {
    const val AFFILIATE = "affiliate"
    const val BARTER = "barter"
    const val ORGANIC = "organic"
    const val UGC_ADS = "ugc_ads"
    val all = listOf("affiliate", "barter", "organic", "ugc_ads")
}

/** one of [CampaignMemberStatuss], or a newer value this version does not know */
typealias CampaignMemberStatus = String

object CampaignMemberStatuss {
    const val POSTED = "posted"
    const val DRAFT_SUBMITTED = "draft_submitted"
    const val COMPLETED = "completed"
    const val INVITED = "invited"
    const val DECLINED = "declined"
    const val APPLIED = "applied"
    const val SELECTED = "selected"
    const val SHIPPED = "shipped"
    const val APPROVED = "approved"
    val all = listOf("posted", "draft_submitted", "completed", "invited", "declined", "applied", "selected", "shipped", "approved")
}

/** one of [ClarifyInputTypes], or a newer value this version does not know */
typealias ClarifyInputType = String

object ClarifyInputTypes {
    const val CHOICE = "choice"
    const val SLIDER = "slider"
    const val TOGGLE = "toggle"
    const val MULTI = "multi"
    val all = listOf("choice", "slider", "toggle", "multi")
}

/** one of [ClipTypes], or a newer value this version does not know */
typealias ClipType = String

object ClipTypes {
    const val TEXT = "text"
    const val STICKER = "sticker"
    const val EFFECT = "effect"
    const val IMAGE = "image"
    const val VIDEO = "video"
    const val AUDIO = "audio"
    val all = listOf("text", "sticker", "effect", "image", "video", "audio")
}

/** one of [ContentStyles], or a newer value this version does not know */
typealias ContentStyle = String

object ContentStyles {
    const val LIVE = "live"
    const val HONEST = "honest"
    const val FUNNY = "funny"
    const val STORY = "story"
    const val HOWTO = "howto"
    const val AESTHETIC = "aesthetic"
    const val UNBOX = "unbox"
    const val VOICEOVER = "voiceover"
    const val DAILY = "daily"
    const val BEFOREAFTER = "beforeafter"
    val all = listOf("live", "honest", "funny", "story", "howto", "aesthetic", "unbox", "voiceover", "daily", "beforeafter")
}

/** one of [CreatorLevels], or a newer value this version does not know */
typealias CreatorLevel = String

object CreatorLevels {
    const val PRO = "pro"
    const val NEW = "new"
    const val RISING = "rising"
    val all = listOf("pro", "new", "rising")
}

/** one of [CrmStages], or a newer value this version does not know */
typealias CrmStage = String

object CrmStages {
    const val LEAD = "lead"
    const val QUOTED = "quoted"
    const val WAITING_SAMPLE = "waiting_sample"
    const val PRODUCING = "producing"
    const val DRAFT_SENT = "draft_sent"
    const val WAITING_PAY = "waiting_pay"
    const val DONE = "done"
    val all = listOf("lead", "quoted", "waiting_sample", "producing", "draft_sent", "waiting_pay", "done")
}

/** one of [DealTypes], or a newer value this version does not know */
typealias DealType = String

object DealTypes {
    const val PAID = "paid"
    const val AFFILIATE = "affiliate"
    const val BARTER = "barter"
    const val RETAINER = "retainer"
    val all = listOf("paid", "affiliate", "barter", "retainer")
}

/** one of [EffectKinds], or a newer value this version does not know */
typealias EffectKind = String

object EffectKinds {
    const val SHAKE = "shake"
    const val FLASH = "flash"
    const val BLUR = "blur"
    const val ZOOM_PULSE = "zoom-pulse"
    const val VIGNETTE = "vignette"
    const val BLACK_WHITE = "black-white"
    const val GLOW = "glow"
    val all = listOf("shake", "flash", "blur", "zoom-pulse", "vignette", "black-white", "glow")
}

/** one of [EmployerKinds], or a newer value this version does not know */
typealias EmployerKind = String

object EmployerKinds {
    const val BRAND = "brand"
    const val SHOP = "shop"
    const val AGENCY = "agency"
    const val PERSON = "person"
    val all = listOf("brand", "shop", "agency", "person")
}

/** one of [EmployerPlanIds], or a newer value this version does not know */
typealias EmployerPlanId = String

object EmployerPlanIds {
    const val FREE = "free"
    const val PRO = "pro"
    const val AGENCY = "agency"
    val all = listOf("free", "pro", "agency")
}

/** one of [HueRanges], or a newer value this version does not know */
typealias HueRange = String

object HueRanges {
    const val RED = "red"
    const val YELLOW = "yellow"
    const val GREEN = "green"
    const val CYAN = "cyan"
    const val BLUE = "blue"
    const val MAGENTA = "magenta"
    val all = listOf("red", "yellow", "green", "cyan", "blue", "magenta")
}

/** one of [ImageFrames], or a newer value this version does not know */
typealias ImageFrame = String

object ImageFrames {
    const val NONE = "none"
    const val ROUNDED = "rounded"
    const val OUTLINE = "outline"
    const val SHADOW = "shadow"
    const val TORN = "torn"
    const val CIRCLE = "circle"
    const val POLAROID = "polaroid"
    val all = listOf("none", "rounded", "outline", "shadow", "torn", "circle", "polaroid")
}

/** one of [ImageLooks], or a newer value this version does not know */
typealias ImageLook = String

object ImageLooks {
    const val PHOTO_CUTOUT = "photo-cutout"
    const val REALISTIC = "realistic"
    const val CARTOON = "cartoon"
    const val PAINTING = "painting"
    const val N3D = "3d"
    const val FLAT_ICON = "flat-icon"
    val all = listOf("photo-cutout", "realistic", "cartoon", "painting", "3d", "flat-icon")
}

/** one of [ImageProviders], or a newer value this version does not know */
typealias ImageProvider = String

object ImageProviders {
    const val GEMINI = "gemini"
    const val OPENAI = "openai"
    val all = listOf("gemini", "openai")
}

/** one of [ImageSources], or a newer value this version does not know */
typealias ImageSource = String

object ImageSources {
    const val GEMINI = "gemini"
    const val OPENAI = "openai"
    const val LIBRARY = "library"
    val all = listOf("gemini", "openai", "library")
}

/** one of [ImageStudioAspects], or a newer value this version does not know */
typealias ImageStudioAspect = String

object ImageStudioAspects {
    const val N1_1 = "1:1"
    const val N3_4 = "3:4"
    const val N9_16 = "9:16"
    const val N4_3 = "4:3"
    val all = listOf("1:1", "3:4", "9:16", "4:3")
}

/** one of [ImageStudioStyles], or a newer value this version does not know */
typealias ImageStudioStyle = String

object ImageStudioStyles {
    const val EDITORIAL_PHOTO = "editorial-photo"
    const val MOOD_SCENE = "mood-scene"
    const val PRODUCT_CUTOUT = "product-cutout"
    const val CUTE_STICKER = "cute-sticker"
    const val N3D_CLEAN = "3d-clean"
    const val WATERCOLOR = "watercolor"
    val all = listOf("editorial-photo", "mood-scene", "product-cutout", "cute-sticker", "3d-clean", "watercolor")
}

/** one of [KeyEases], or a newer value this version does not know */
typealias KeyEase = String

object KeyEases {
    const val CUSTOM = "custom"
    const val LINEAR = "linear"
    const val IN = "in"
    const val OUT = "out"
    const val IN_OUT = "in-out"
    const val SINE_IN = "sine-in"
    const val SINE_OUT = "sine-out"
    const val SINE_IN_OUT = "sine-in-out"
    const val QUAD_IN = "quad-in"
    const val QUAD_OUT = "quad-out"
    const val QUAD_IN_OUT = "quad-in-out"
    const val EXPO_IN = "expo-in"
    const val EXPO_OUT = "expo-out"
    const val EXPO_IN_OUT = "expo-in-out"
    const val BACK_IN = "back-in"
    const val BACK_OUT = "back-out"
    const val BACK_IN_OUT = "back-in-out"
    const val BOUNCE_OUT = "bounce-out"
    const val ELASTIC_OUT = "elastic-out"
    val all = listOf("custom", "linear", "in", "out", "in-out", "sine-in", "sine-out", "sine-in-out", "quad-in", "quad-out", "quad-in-out", "expo-in", "expo-out", "expo-in-out", "back-in", "back-out", "back-in-out", "bounce-out", "elastic-out")
}

/** one of [KeyProps], or a newer value this version does not know */
typealias KeyProp = String

object KeyProps {
    const val X = "x"
    const val Y = "y"
    const val SCALE = "scale"
    const val ROTATION = "rotation"
    const val OPACITY = "opacity"
    const val VOLUME = "volume"
    val all = listOf("x", "y", "scale", "rotation", "opacity", "volume")
}

/** one of [LoopMotionTypes], or a newer value this version does not know */
typealias LoopMotionType = String

object LoopMotionTypes {
    const val NONE = "none"
    const val FLOAT = "float"
    const val SWAY = "sway"
    const val PULSE = "pulse"
    const val HEARTBEAT = "heartbeat"
    const val WIGGLE = "wiggle"
    const val JITTER = "jitter"
    const val SPIN = "spin"
    val all = listOf("none", "float", "sway", "pulse", "heartbeat", "wiggle", "jitter", "spin")
}

/** one of [MarketCategorys], or a newer value this version does not know */
typealias MarketCategory = String

object MarketCategorys {
    const val BEAUTY = "beauty"
    const val FASHION = "fashion"
    const val FOOD = "food"
    const val TRAVEL = "travel"
    const val MOM = "mom"
    const val PET = "pet"
    const val TECH = "tech"
    const val HOME = "home"
    const val HEALTH = "health"
    const val UGC = "ugc"
    const val LIVE = "live"
    val all = listOf("beauty", "fashion", "food", "travel", "mom", "pet", "tech", "home", "health", "ugc", "live")
}

/** one of [MediaKinds], or a newer value this version does not know */
typealias MediaKind = String

object MediaKinds {
    const val IMAGE = "image"
    const val VIDEO = "video"
    const val AUDIO = "audio"
    val all = listOf("image", "video", "audio")
}

/** one of [MemoryEventKinds], or a newer value this version does not know */
typealias MemoryEventKind = String

object MemoryEventKinds {
    const val CLARIFY = "clarify"
    const val REVISE = "revise"
    const val STYLE = "style"
    const val TEMPLATE = "template"
    val all = listOf("clarify", "revise", "style", "template")
}

/** one of [OpTools], or a newer value this version does not know */
typealias OpTool = String

object OpTools {
    const val MUSIC = "music"
    const val SFX = "sfx"
    const val TEXT = "text"
    const val CAPTIONS = "captions"
    const val ZOOM = "zoom"
    const val STICKER = "sticker"
    const val EFFECT = "effect"
    const val IMAGE = "image"
    const val OVERLAY = "overlay"
    val all = listOf("music", "sfx", "text", "captions", "zoom", "sticker", "effect", "image", "overlay")
}

/** one of [OrderActions], or a newer value this version does not know */
typealias OrderAction = String

object OrderActions {
    const val PAY = "pay"
    const val SUBMIT_DRAFT = "submit_draft"
    const val REQUEST_REVISION = "request_revision"
    const val APPROVE_DRAFT = "approve_draft"
    const val SUBMIT_POST = "submit_post"
    const val CONFIRM_POST = "confirm_post"
    const val CANCEL = "cancel"
    const val DISPUTE = "dispute"
    const val SET_TRACKING = "set_tracking"
    const val CONFIRM_RECEIVED = "confirm_received"
    const val SUBMIT_SPARK_CODE = "submit_spark_code"
    const val HANDOFF_PROJECT = "handoff_project"
    const val ACCEPT_TERMS = "accept_terms"
    val all = listOf("pay", "submit_draft", "request_revision", "approve_draft", "submit_post", "confirm_post", "cancel", "dispute", "set_tracking", "confirm_received", "submit_spark_code", "handoff_project", "accept_terms")
}

/** one of [OrderPartys], or a newer value this version does not know */
typealias OrderParty = String

object OrderPartys {
    const val CREATOR = "creator"
    const val BUYER = "buyer"
    const val SYSTEM = "system"
    val all = listOf("creator", "buyer", "system")
}

/** one of [OrderStatuss], or a newer value this version does not know */
typealias OrderStatus = String

object OrderStatuss {
    const val POSTED = "posted"
    const val AWAITING_PAYMENT = "awaiting_payment"
    const val IN_PROGRESS = "in_progress"
    const val DRAFT_SUBMITTED = "draft_submitted"
    const val REVISION_REQUESTED = "revision_requested"
    const val DRAFT_APPROVED = "draft_approved"
    const val COMPLETED = "completed"
    const val CANCELLED = "cancelled"
    const val DISPUTED = "disputed"
    const val REFUNDED = "refunded"
    val all = listOf("posted", "awaiting_payment", "in_progress", "draft_submitted", "revision_requested", "draft_approved", "completed", "cancelled", "disputed", "refunded")
}

/** one of [OverlayLayouts], or a newer value this version does not know */
typealias OverlayLayout = String

object OverlayLayouts {
    const val PIP = "pip"
    const val CUTAWAY = "cutaway"
    const val SPLIT = "split"
    val all = listOf("pip", "cutaway", "split")
}

/** one of [PackageTiers], or a newer value this version does not know */
typealias PackageTier = String

object PackageTiers {
    const val STANDARD = "standard"
    const val BASIC = "basic"
    const val PREMIUM = "premium"
    val all = listOf("standard", "basic", "premium")
}

/** one of [PatchFields], or a newer value this version does not know */
typealias PatchField = String

object PatchFields {
    const val X = "x"
    const val TEXT = "text"
    const val EFFECT = "effect"
    const val START = "start"
    const val END = "end"
    const val Y = "y"
    const val SCALE = "scale"
    const val ROTATION = "rotation"
    const val OPACITY = "opacity"
    const val SIZE = "size"
    const val SIZEMUL = "sizeMul"
    const val COLOR = "color"
    const val FONT = "font"
    const val WEIGHT = "weight"
    const val BACKGROUND = "background"
    const val STROKECOLOR = "strokeColor"
    const val STROKEWIDTH = "strokeWidth"
    const val HIGHLIGHTCOLOR = "highlightColor"
    const val HIGHLIGHTS = "highlights"
    const val PRESET = "preset"
    const val ANIMATIONIN = "animationIn"
    const val ANIMATIONOUT = "animationOut"
    const val VOLUME = "volume"
    const val VOLUMEMUL = "volumeMul"
    const val MUTED = "muted"
    const val SPEED = "speed"
    const val EMOJI = "emoji"
    const val INTENSITY = "intensity"
    const val ASPECTRATIO = "aspectRatio"
    const val FILTERPRESET = "filterPreset"
    const val MOTION = "motion"
    const val UNDERLINE = "underline"
    const val ARC = "arc"
    const val FRAME = "frame"
    val all = listOf("x", "text", "effect", "start", "end", "y", "scale", "rotation", "opacity", "size", "sizeMul", "color", "font", "weight", "background", "strokeColor", "strokeWidth", "highlightColor", "highlights", "preset", "animationIn", "animationOut", "volume", "volumeMul", "muted", "speed", "emoji", "intensity", "aspectRatio", "filterPreset", "motion", "underline", "arc", "frame")
}

/** one of [PaymentKinds], or a newer value this version does not know */
typealias PaymentKind = String

object PaymentKinds {
    const val STYLE_PACK = "style_pack"
    const val CREDITS = "credits"
    const val PRO_PLAN = "pro_plan"
    const val EMPLOYER_PRO = "employer_pro"
    const val AGENCY_PLAN = "agency_plan"
    const val UGC_PACK = "ugc_pack"
    const val ORDER = "order"
    const val CAMPAIGN = "campaign"
    const val JOB_FEATURED = "job_featured"
    const val PROFILE_BOOST = "profile_boost"
    val all = listOf("style_pack", "credits", "pro_plan", "employer_pro", "agency_plan", "ugc_pack", "order", "campaign", "job_featured", "profile_boost")
}

/** one of [PaymentModes], or a newer value this version does not know */
typealias PaymentMode = String

object PaymentModes {
    const val AUTO = "auto"
    const val MANUAL = "manual"
    const val TEST = "test"
    const val CLOSED = "closed"
    val all = listOf("auto", "manual", "test", "closed")
}

/** one of [PaymentStatuss], or a newer value this version does not know */
typealias PaymentStatus = String

object PaymentStatuss {
    const val PAID = "paid"
    const val CANCELLED = "cancelled"
    const val REVIEW = "review"
    const val PENDING = "pending"
    const val REJECTED = "rejected"
    const val EXPIRED = "expired"
    val all = listOf("paid", "cancelled", "review", "pending", "rejected", "expired")
}

/** one of [PayStatuss], or a newer value this version does not know */
typealias PayStatus = String

object PayStatuss {
    const val PAID = "paid"
    const val NONE = "none"
    const val WAITING = "waiting"
    val all = listOf("paid", "none", "waiting")
}

/** one of [PictureKinds], or a newer value this version does not know */
typealias PictureKind = String

object PictureKinds {
    const val FOOD = "food"
    const val PERSON = "person"
    const val OTHER = "other"
    const val PRODUCT = "product"
    const val SCREENSHOT = "screenshot"
    const val CHART = "chart"
    const val PROMO = "promo"
    const val BEFORE_AFTER = "before-after"
    const val LOGO = "logo"
    const val SCENERY = "scenery"
    const val DOCUMENT = "document"
    val all = listOf("food", "person", "other", "product", "screenshot", "chart", "promo", "before-after", "logo", "scenery", "document")
}

/** one of [PictureLayouts], or a newer value this version does not know */
typealias PictureLayout = String

object PictureLayouts {
    const val STICKER = "sticker"
    const val FULL = "full"
    const val CENTER = "center"
    const val PACKSHOT = "packshot"
    const val PIP = "pip"
    const val SIDE = "side"
    val all = listOf("sticker", "full", "center", "packshot", "pip", "side")
}

/** one of [PlanIds], or a newer value this version does not know */
typealias PlanId = String

object PlanIds {
    const val FREE = "free"
    const val PRO = "pro"
    val all = listOf("free", "pro")
}

/** one of [PlannerKinds], or a newer value this version does not know */
typealias PlannerKind = String

object PlannerKinds {
    const val CONTENT = "content"
    const val JOB = "job"
    const val INCOME = "income"
    val all = listOf("content", "job", "income")
}

/** one of [PlannerStatuss], or a newer value this version does not know */
typealias PlannerStatus = String

object PlannerStatuss {
    const val IDEA = "idea"
    const val SCRIPT = "script"
    const val SHOOT = "shoot"
    const val EDIT = "edit"
    const val READY = "ready"
    const val POSTED = "posted"
    val all = listOf("idea", "script", "shoot", "edit", "ready", "posted")
}

/** one of [RemovableTargets], or a newer value this version does not know */
typealias RemovableTarget = String

object RemovableTargets {
    const val TEMPLATE = "template"
    const val JOB = "job"
    const val MESSAGE = "message"
    const val SERVICE = "service"
    const val REVIEW = "review"
    const val STYLE_PACK = "style_pack"
    val all = listOf("template", "job", "message", "service", "review", "style_pack")
}

/** one of [ReportOutcomes], or a newer value this version does not know */
typealias ReportOutcome = String

object ReportOutcomes {
    const val ACTION_TAKEN = "action_taken"
    const val NO_ACTION = "no_action"
    val all = listOf("action_taken", "no_action")
}

/** one of [ReportReasons], or a newer value this version does not know */
typealias ReportReason = String

object ReportReasons {
    const val SCAM = "scam"
    const val HARASSMENT = "harassment"
    const val SEXUAL = "sexual"
    const val DANGER = "danger"
    const val FAKE = "fake"
    const val COPYRIGHT = "copyright"
    const val SPAM = "spam"
    const val OTHER = "other"
    val all = listOf("scam", "harassment", "sexual", "danger", "fake", "copyright", "spam", "other")
}

/** one of [ReportTargets], or a newer value this version does not know */
typealias ReportTarget = String

object ReportTargets {
    const val TEMPLATE = "template"
    const val JOB = "job"
    const val USER = "user"
    const val MESSAGE = "message"
    const val SERVICE = "service"
    const val REVIEW = "review"
    const val STYLE_PACK = "style_pack"
    val all = listOf("template", "job", "user", "message", "service", "review", "style_pack")
}

/** one of [ReviewAccessModes], or a newer value this version does not know */
typealias ReviewAccessMode = String

object ReviewAccessModes {
    const val PUBLIC = "public"
    const val PASSWORD = "password"
    const val EMAILS = "emails"
    val all = listOf("public", "password", "emails")
}

/** one of [ReviewTags], or a newer value this version does not know */
typealias ReviewTag = String

object ReviewTags {
    const val MUSIC = "music"
    const val CAPTION = "caption"
    const val PACE = "pace"
    const val FDA = "fda"
    const val VISUAL = "visual"
    const val HOOK = "hook"
    val all = listOf("music", "caption", "pace", "fda", "visual", "hook")
}

/** one of [ReviseTargetRoles], or a newer value this version does not know */
typealias ReviseTargetRole = String

object ReviseTargetRoles {
    const val MUSIC = "music"
    const val SFX = "sfx"
    const val CAPTION = "caption"
    const val LABEL = "label"
    const val STICKER = "sticker"
    const val EFFECT = "effect"
    const val OVERLAY = "overlay"
    const val TITLE = "title"
    const val CTA = "cta"
    const val PRICE = "price"
    const val ALL_TEXT = "all-text"
    const val VIDEO = "video"
    val all = listOf("music", "sfx", "caption", "label", "sticker", "effect", "overlay", "title", "cta", "price", "all-text", "video")
}

/** one of [Roles], or a newer value this version does not know */
typealias Role = String

object Roles {
    const val CREATOR = "creator"
    const val BRAND = "brand"
    val all = listOf("creator", "brand")
}

/** one of [SiteEventKinds], or a newer value this version does not know */
typealias SiteEventKind = String

object SiteEventKinds {
    const val VIEW = "view"
    const val EDITOR_OPEN = "editor_open"
    const val EXPORT = "export"
    const val TEMPLATE_USE = "template_use"
    val all = listOf("view", "editor_open", "export", "template_use")
}

/** one of [SlotMotions], or a newer value this version does not know */
typealias SlotMotion = String

object SlotMotions {
    const val NONE = "none"
    const val PUNCH_IN = "punch-in"
    const val SLOW_PUSH = "slow-push"
    const val SHAKE = "shake"
    val all = listOf("none", "punch-in", "slow-push", "shake")
}

/** one of [SocialPlatforms], or a newer value this version does not know */
typealias SocialPlatform = String

object SocialPlatforms {
    const val TIKTOK = "tiktok"
    const val INSTAGRAM = "instagram"
    const val YOUTUBE = "youtube"
    const val FACEBOOK = "facebook"
    const val LEMON8 = "lemon8"
    const val SHOPEE = "shopee"
    const val X = "x"
    val all = listOf("tiktok", "instagram", "youtube", "facebook", "lemon8", "shopee", "x")
}

/** one of [SoundKinds], or a newer value this version does not know */
typealias SoundKind = String

object SoundKinds {
    const val MUSIC = "music"
    const val SFX = "sfx"
    val all = listOf("music", "sfx")
}

/** one of [StickerCorners], or a newer value this version does not know */
typealias StickerCorner = String

object StickerCorners {
    const val CENTER = "center"
    const val TOP_LEFT = "top-left"
    const val TOP_RIGHT = "top-right"
    const val BOTTOM_LEFT = "bottom-left"
    const val BOTTOM_RIGHT = "bottom-right"
    val all = listOf("center", "top-left", "top-right", "bottom-left", "bottom-right")
}

/** one of [StylePresets], or a newer value this version does not know */
typealias StylePreset = String

object StylePresets {
    const val KOL_REVIEW = "kol-review"
    const val BEAUTY_GLAM = "beauty-glam"
    const val TEEN_FAST = "teen-fast"
    const val TIKTOK_SHOP = "tiktok-shop"
    const val HONEST_REVIEW = "honest-review"
    const val LEMON8_MINIMAL = "lemon8-minimal"
    const val CUSTOM = "custom"
    val all = listOf("kol-review", "beauty-glam", "teen-fast", "tiktok-shop", "honest-review", "lemon8-minimal", "custom")
}

/** one of [TemplateCategorys], or a newer value this version does not know */
typealias TemplateCategory = String

object TemplateCategorys {
    const val BEAUTY = "beauty"
    const val FASHION = "fashion"
    const val FOOD = "food"
    const val TRAVEL = "travel"
    const val HOME = "home"
    const val SHOP = "shop"
    const val REVIEW = "review"
    const val PERFUME = "perfume"
    const val SKINCARE = "skincare"
    const val SUPPLEMENT = "supplement"
    const val GADGET = "gadget"
    const val TUTORIAL = "tutorial"
    const val VLOG = "vlog"
    const val MEME = "meme"
    val all = listOf("beauty", "fashion", "food", "travel", "home", "shop", "review", "perfume", "skincare", "supplement", "gadget", "tutorial", "vlog", "meme")
}

/** one of [TemplateSorts], or a newer value this version does not know */
typealias TemplateSort = String

object TemplateSorts {
    const val FREE = "free"
    const val RECOMMENDED = "recommended"
    const val POPULAR = "popular"
    const val NEW = "new"
    const val PAID = "paid"
    val all = listOf("free", "recommended", "popular", "new", "paid")
}

/** one of [TemplateSources], or a newer value this version does not know */
typealias TemplateSource = String

object TemplateSources {
    const val EDITY = "edity"
    const val COMMUNITY = "community"
    const val AI = "ai"
    val all = listOf("edity", "community", "ai")
}

/** one of [TextPositions], or a newer value this version does not know */
typealias TextPosition = String

object TextPositions {
    const val TOP = "top"
    const val UPPER = "upper"
    const val MIDDLE = "middle"
    const val LOWER = "lower"
    const val BOTTOM = "bottom"
    val all = listOf("top", "upper", "middle", "lower", "bottom")
}

/** one of [TextRoles], or a newer value this version does not know */
typealias TextRole = String

object TextRoles {
    const val CAPTION = "caption"
    const val CTA = "cta"
    const val PRICE = "price"
    const val HEADLINE = "headline"
    const val KEYWORD = "keyword"
    const val PRODUCT_HEADER = "product-header"
    const val BADGE = "badge"
    val all = listOf("caption", "cta", "price", "headline", "keyword", "product-header", "badge")
}

/** one of [TrackKinds], or a newer value this version does not know */
typealias TrackKind = String

object TrackKinds {
    const val TEXT = "text"
    const val EFFECT = "effect"
    const val OVERLAY = "overlay"
    const val VIDEO = "video"
    const val AUDIO = "audio"
    val all = listOf("text", "effect", "overlay", "video", "audio")
}

/** one of [TransitionTypes], or a newer value this version does not know */
typealias TransitionType = String

object TransitionTypes {
    const val NONE = "none"
    const val ZOOM = "zoom"
    const val SHAKE = "shake"
    const val FADE = "fade"
    const val SLIDE_UP = "slide-up"
    const val SLIDE_DOWN = "slide-down"
    const val SLIDE_LEFT = "slide-left"
    const val SLIDE_RIGHT = "slide-right"
    const val ZOOM_OUT = "zoom-out"
    const val SPIN = "spin"
    const val CIRCLE = "circle"
    const val FLASH = "flash"
    const val WHIP = "whip"
    const val BLUR = "blur"
    const val DIP_BLACK = "dip-black"
    const val DIP_WHITE = "dip-white"
    const val WIPE_LEFT = "wipe-left"
    const val WIPE_RIGHT = "wipe-right"
    const val WIPE_UP = "wipe-up"
    const val WIPE_DOWN = "wipe-down"
    val all = listOf("none", "zoom", "shake", "fade", "slide-up", "slide-down", "slide-left", "slide-right", "zoom-out", "spin", "circle", "flash", "whip", "blur", "dip-black", "dip-white", "wipe-left", "wipe-right", "wipe-up", "wipe-down")
}

/** one of [UgcPackIds], or a newer value this version does not know */
typealias UgcPackId = String

object UgcPackIds {
    const val STARTER5 = "starter5"
    const val GROWTH10 = "growth10"
    val all = listOf("starter5", "growth10")
}

/** one of [UserStatuss], or a newer value this version does not know */
typealias UserStatus = String

object UserStatuss {
    const val STANDARD = "standard"
    const val TRIAL = "trial"
    const val SUSPENDED = "suspended"
    val all = listOf("standard", "trial", "suspended")
}

@Serializable
data class AIJob(
    val id: String = "",
    /** a stage name ("plan", "revise"…), "upload" (the hand-off of a clip), "image" or "hooks" */
    val kind: String = "",
    val status: String = "",
    val runId: String? = null,
    val step: String? = null,
    val projectId: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    /** the result is kept until then */
    val expiresAt: String = "",
    /** where the finished result is: GET this path, as often as needed, at no cost */
    val resultPath: String? = null,
    /** whole credits taken for it; 0 while it runs and when it failed */
    val credits: Double = 0.0,
    /** nothing was taken from the account (trial account, free preview) */
    val free: Boolean = false,
    val error: String? = null,
    val errorStatus: Double? = null,
)

@Serializable
data class AIJobList(
    /** newest first */
    val jobs: List<AIJob> = emptyList(),
    /** days a result is kept */
    val keepDays: Double = 0.0,
    /** pass as `before` for the next page; missing on the last one */
    val nextBefore: String? = null,
)

@Serializable
data class AppCatalog(
    /** also the ETag: send it back as If-None-Match and an unchanged catalog answers 304 */
    val version: String = "",
    /** value → Thai word, by the name of the list */
    val labels: Map<String, Map<String, String>> = emptyMap(),
    val fees: Map<String, Double> = emptyMap(),
    val editor: AppCatalogEditor = AppCatalogEditor(),
    /** file addresses are absolute here */
    val library: AppCatalogLibrary = AppCatalogLibrary(),
)

@Serializable
data class AppCatalogEditor(
    val aspects: Map<String, AppCatalogEditorAspects> = emptyMap(),
    val animations: Map<String, String> = emptyMap(),
    val transitions: Map<String, String> = emptyMap(),
    val motions: Map<String, String> = emptyMap(),
    val frames: Map<String, String> = emptyMap(),
    val effects: Map<String, String> = emptyMap(),
    /** font key → family name on Google Fonts */
    val fonts: Map<String, String> = emptyMap(),
    val filterPresets: Map<String, AppFilterPreset> = emptyMap(),
    val textPresets: Map<String, AppTextPreset> = emptyMap(),
    /** retired preset id → the one that replaced it */
    val legacyPresets: Map<String, String> = emptyMap(),
)

@Serializable
data class AppCatalogEditorAspects(
    val w: Double = 0.0,
    val h: Double = 0.0,
    val label: String = "",
)

@Serializable
data class AppCatalogLibrary(
    val music: List<LibrarySound> = emptyList(),
    val sfx: List<LibrarySound> = emptyList(),
)

@Serializable
data class AppFilterPreset(
    val label: String = "",
    val desc: String = "",
    val values: AppFilterPresetValues = AppFilterPresetValues(),
)

@Serializable
data class AppFilterPresetValues(
    /** -1..1: darkens or lifts the bright tones (0 = unchanged) */
    val highlights: Double? = null,
    /** 0..1, lifts the darkest tones for a washed film look */
    val fade: Double? = null,
    val blur: Double = 0.0,
    val vignette: Double = 0.0,
    val contrast: Double = 0.0,
    val brightness: Double = 0.0,
    val saturation: Double = 0.0,
    val temperature: Double = 0.0,
    /** colour wheel turn in degrees, -180..180 (0 = unchanged) */
    val hue: Double? = null,
    /** -1..1 (green..magenta), 0 = unchanged */
    val tint: Double? = null,
    /** -1..1: darkens or lifts the dark tones (0 = unchanged) */
    val shadows: Double? = null,
    /** 0..1 */
    val sharpen: Double? = null,
    /** 0..1 film grain */
    val grain: Double? = null,
    /** master tone curve from (0,0) to (1,1), x ascending; absent = a straight line */
    val curve: List<CurvePoint>? = null,
    /** shifts for one colour family at a time */
    val hsl: Map<String, HueShift>? = null,
)

@Serializable
data class AppSettings(
    /** "offer" = a newer version is out, "required" = this one no longer works with the server */
    val update: String = "",
    /** empty until the app is in the store */
    val storeUrl: String = "",
    /** shown as a notice when not empty */
    val message: String = "",
    val webOrigin: String = "",
    /** host of /api/auth */
    val authOrigin: String = "",
    val supportUrl: String = "",
    /** Native OAuth client IDs. Browser availability is advertised by the auth host separately. */
    val google: AppSettingsGoogle = AppSettingsGoogle(),
    val features: AppSettingsFeatures = AppSettingsFeatures(),
    val uploads: UploadStatus = UploadStatus(),
)

@Serializable
data class AppSettingsFeatures(
    /** anything can be paid for at all */
    val payments: Boolean = false,
    /** what the stores count as digital goods: credits, Pro, paid templates, style packs, boosts. Paying a creator is not */
    val digitalSales: Boolean = false,
    val apple: Boolean = false,
    val push: Boolean = false,
    val styles: Boolean = false,
)

@Serializable
data class AppSettingsGoogle(
    val webClientId: String? = null,
    val iosClientId: String? = null,
    val androidClientId: String? = null,
)

@Serializable
data class AppTextPreset(
    val label: String = "",
    val role: String = "",
    val desc: String = "",
    val style: TextStyle = TextStyle(),
)

@Serializable
data class AssetUnderstanding(
    val assetId: String = "",
    val assetName: String = "",
    val duration: Double = 0.0,
    val chunks: List<AssetUnderstandingChunk> = emptyList(),
    /** deterministic signal pass */
    val signalSilences: List<AssetUnderstandingSignalSilence> = emptyList(),
    val summary: String = "",
    /** true when the raw footage already has background music playing under the speech */
    val hasExistingMusic: Boolean? = null,
    val transcript: List<TimedText> = emptyList(),
    val products: List<ChunkProduct> = emptyList(),
    val existingText: List<ExistingTextRegion> = emptyList(),
    val scenes: List<AssetUnderstandingScene> = emptyList(),
    val silenceReview: List<AssetUnderstandingSilenceReview> = emptyList(),
    val fillers: List<TimedText> = emptyList(),
    val retakes: List<AssetUnderstandingRetake> = emptyList(),
    val highlights: List<AssetUnderstandingHighlight> = emptyList(),
    val claims: List<AssetUnderstandingClaim> = emptyList(),
)

@Serializable
data class AssetUnderstandingChunk(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val ok: Boolean = false,
)

@Serializable
data class AssetUnderstandingClaim(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val text: String = "",
    val risk: String = "",
    val note: String = "",
)

@Serializable
data class AssetUnderstandingHighlight(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val why: String = "",
    val score: Double = 0.0,
    val hook: Boolean = false,
)

@Serializable
data class AssetUnderstandingRetake(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val reason: String = "",
)

@Serializable
data class AssetUnderstandingScene(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val description: String = "",
    val shot: String = "",
    val productVisible: Boolean = false,
    val faceRegion: String = "",
    /** left and right edge of what has to stay on screen (face + the thing being held up), 0–1000 from the left of the picture. 0 and 0 = nothing in particular. Missing on analyses made before this was asked. */
    val keepLeft: Double? = null,
    val keepRight: Double? = null,
)

@Serializable
data class AssetUnderstandingSignalSilence(
    val start: Double = 0.0,
    val end: Double = 0.0,
)

@Serializable
data class AssetUnderstandingSilenceReview(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val verdict: String = "",
    val reason: String = "",
)

@Serializable
data class BlockedPerson(
    /** of the block, for DELETE /v1/safety/blocks/:id */
    val id: String = "",
    val name: String = "",
    val avatar: String? = null,
    /** their creator profile's handle, when it is public */
    val handle: String? = null,
    val at: String = "",
)

@Serializable
data class BrandViewRadar(
    val isPro: Boolean = false,
    val views7d: Double = 0.0,
    val views30d: Double = 0.0,
    val rateCardClicks30d: Double = 0.0,
    val clipClicks30d: Double = 0.0,
    val inquiries30d: Double = 0.0,
    val recentEvents: List<BrandViewRadarRecentEvent>? = null,
    val topTargets: List<BrandViewRadarTopTarget>? = null,
    /** what waits for an answer first; the first page of GET /v1/mediakit/hub/inquiries */
    val inquiries: List<MediaInquiry> = emptyList(),
    val inquiriesPage: PageInfo = PageInfo(),
    /** how many wait for an answer */
    val inquiriesNew: Double = 0.0,
)

@Serializable
data class BrandViewRadarRecentEvent(
    val id: String = "",
    val at: String = "",
    val action: String = "",
    val company: String = "",
    val category: String = "",
    val targetId: String? = null,
)

@Serializable
data class BrandViewRadarTopTarget(
    val targetId: String = "",
    val label: String = "",
    val clicks: Double = 0.0,
)

@Serializable
data class Campaign(
    val id: String = "",
    val employerUserId: String = "",
    val title: String = "",
    val goal: CampaignGoal = "",
    val productName: String = "",
    val category: MarketCategory = "",
    val platforms: List<SocialPlatform> = emptyList(),
    val brief: Map<String, JsonElement> = emptyMap(),
    val budgetPerCreator: Double = 0.0,
    val creatorsWanted: Double = 0.0,
    val evergreen: Boolean = false,
    val threeHooks: Boolean = false,
    val sparkAdsDays: Double = 0.0,
    val editableHandoff: Boolean = false,
    val sendsProduct: Boolean = false,
    val agreementText: String = "",
    val status: String = "",
    /** which of the employer's brands this is for (agencies run several) */
    val brandName: String = "",
    /** days to the first draft */
    val days: Double = 0.0,
    /** the public job post creators apply through */
    val jobId: String? = null,
    /** that post takes applications right now (GET /v1/employer/campaigns/:id only) */
    val jobOpen: Boolean? = null,
    /** the Edity team took that post down: nobody new can be invited or hired (GET /v1/employer/campaigns/:id only) */
    val jobRemoved: Boolean? = null,
    /** hires are paid from this prepaid pack */
    val packOrderId: String? = null,
    val memberCount: Double? = null,
    val hiredCount: Double? = null,
    val createdAt: String = "",
)

@Serializable
data class CampaignInvite(
    val id: String = "",
    val status: CampaignMemberStatus = "",
    val note: String = "",
    val createdAt: String = "",
    val orderId: String? = null,
    /** what this creator asked for when they said yes */
    val price: Double? = null,
    /** paid from a pack: the price is set and cannot be negotiated */
    val fixedPrice: Boolean = false,
    val campaign: CampaignInviteCampaign = CampaignInviteCampaign(),
)

@Serializable
data class CampaignInviteCampaign(
    val id: String = "",
    val platforms: List<SocialPlatform> = emptyList(),
    val title: String = "",
    val goal: CampaignGoal = "",
    val productName: String = "",
    val category: MarketCategory = "",
    val budgetPerCreator: Double = 0.0,
    val threeHooks: Boolean = false,
    val evergreen: Boolean = false,
    val sparkAdsDays: Double = 0.0,
    val editableHandoff: Boolean = false,
    val sendsProduct: Boolean = false,
    val agreementText: String = "",
    /** which of the employer's brands this is for (agencies run several) */
    val brandName: String = "",
    /** days to the first draft */
    val days: Double = 0.0,
    val brief: Map<String, JsonElement> = emptyMap(),
    /** the brief in plain lines */
    val details: String = "",
)

@Serializable
data class CampaignMember(
    val id: String = "",
    val campaignId: String = "",
    val creatorId: String = "",
    val creator: CreatorCard? = null,
    /** before hiring: the invitation; after: follows the order */
    val status: CampaignMemberStatus = "",
    /** what the creator asked for; missing = the campaign's budget */
    val price: Double? = null,
    /** the creator's message when they applied */
    val message: String = "",
    val orderId: String? = null,
    val order: CampaignMemberOrder? = null,
    val note: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class CampaignMemberOrder(
    val id: String = "",
    val status: OrderStatus = "",
    val price: Double = 0.0,
    val trackingNo: String = "",
    val carrier: String = "",
    val sparkCode: String = "",
    val reviewToken: String? = null,
    val postUrl: String = "",
    val dueAt: String? = null,
    val stuck: Boolean? = null,
)

@Serializable
data class ChannelClip(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val thumb: String? = null,
    /** when it was posted */
    val postedAt: String? = null,
    val views: Double = 0.0,
    val likes: Double = 0.0,
    val comments: Double = 0.0,
    val shares: Double = 0.0,
    /** likes, comments and shares of every 100 views; missing without views */
    val engagementPct: Double? = null,
    val source: String = "",
)

@Serializable
data class ChannelClipInput(
    val url: String = "",
    val title: String? = null,
    /** YYYY-MM-DD */
    val postedAt: String? = null,
    val views: Double? = null,
    val likes: Double? = null,
    val comments: Double? = null,
    val shares: Double? = null,
)

@Serializable
data class ChannelConnect(
    val url: String = "",
)

@Serializable
data class ChannelDay(
    /** YYYY-MM-DD, Thai time */
    val day: String = "",
    val followers: Double? = null,
    /** likes of all clips together */
    val likes: Double? = null,
    val videos: Double? = null,
    /** manual: typed in by the creator. tiktok: read from TikTok with their permission */
    val source: String = "",
)

@Serializable
data class ChannelInput(
    /** a profile link or a handle */
    val account: String? = null,
    val followers: Double? = null,
    val likes: Double? = null,
    val videos: Double? = null,
)

@Serializable
data class ChannelStats(
    /** none: nothing given yet. manual: the creator types the numbers. tiktok: connected */
    val source: String = "",
    /** this server has the keys to connect a TikTok account */
    val canConnect: Boolean = false,
    /** without the @ */
    val handle: String? = null,
    val url: String? = null,
    /** the newest numbers, whichever day they are from */
    val latest: ChannelDay? = null,
    /** one row for each day that has numbers, oldest first, a year at most */
    val days: List<ChannelDay> = emptyList(),
    /** newest first, 50 at most */
    val clips: List<ChannelClip> = emptyList(),
    /** of the clips above */
    val avgViews: Double? = null,
    val engagementPct: Double? = null,
    /** when TikTok was last read */
    val syncedAt: String? = null,
    /** TikTok no longer answers for this account: connect it again */
    val expired: Boolean? = null,
    /** what the creator profile says about TikTok, to start the form with */
    val profile: ChannelStatsProfile? = null,
)

@Serializable
data class ChannelStatsProfile(
    val url: String? = null,
    val followers: Double? = null,
)

@Serializable
data class ChromaKey(
    val color: String = "",
    /** 0..1, how far from the key colour still counts as background */
    val tolerance: Double = 0.0,
    /** 0..1, width of the soft edge */
    val softness: Double = 0.0,
    /** 0..1, how much of the key colour's cast is taken out of what stays */
    val spill: Double = 0.0,
)

@Serializable
data class ChunkAnalysis(
    val summary: String = "",
    /** true when the raw footage already has background music playing under the speech */
    val hasExistingMusic: Boolean? = null,
    val transcript: List<TimedText> = emptyList(),
    val products: List<ChunkProduct> = emptyList(),
    val existingText: List<ExistingTextRegion> = emptyList(),
    val scenes: List<ChunkAnalysisScene> = emptyList(),
    val silenceReview: List<ChunkAnalysisSilenceReview> = emptyList(),
    val fillers: List<TimedText> = emptyList(),
    val retakes: List<ChunkAnalysisRetake> = emptyList(),
    val highlights: List<ChunkAnalysisHighlight> = emptyList(),
    val claims: List<ChunkAnalysisClaim> = emptyList(),
)

@Serializable
data class ChunkAnalysisClaim(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val text: String = "",
    val risk: String = "",
    val note: String = "",
)

@Serializable
data class ChunkAnalysisHighlight(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val why: String = "",
    val score: Double = 0.0,
    val hook: Boolean = false,
)

@Serializable
data class ChunkAnalysisRetake(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val reason: String = "",
)

@Serializable
data class ChunkAnalysisScene(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val description: String = "",
    val shot: String = "",
    val productVisible: Boolean = false,
    val faceRegion: String = "",
    /** left and right edge of what has to stay on screen (face + the thing being held up), 0–1000 from the left of the picture. 0 and 0 = nothing in particular. Missing on analyses made before this was asked. */
    val keepLeft: Double? = null,
    val keepRight: Double? = null,
)

@Serializable
data class ChunkAnalysisSilenceReview(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val verdict: String = "",
    val reason: String = "",
)

@Serializable
data class ChunkProduct(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val index: Double = 0.0,
    val brand: String = "",
    val name: String = "",
    val notes: List<String> = emptyList(),
    val verdict: String = "",
    val note: String = "",
)

@Serializable
data class ClarifyCondition(
    val question: String = "",
    val `in`: List<String>? = null,
    val notIn: List<String>? = null,
)

@Serializable
data class ClarifyOption(
    val id: String = "",
    val label: String = "",
    val desc: String = "",
    val recommended: Boolean = false,
    /** a small picture of what this option looks like */
    val preview: String? = null,
    /** pictures per answer of another question (see ClarifyQuestion.previewFrom) */
    val previews: Map<String, String>? = null,
    /** only offered while this holds */
    val showWhen: ClarifyCondition? = null,
)

@Serializable
data class ClarifyPayload(
    val intro: String = "",
    val questions: List<ClarifyQuestion> = emptyList(),
)

@Serializable
data class ClarifyQuestion(
    val id: String = "",
    val topic: String = "",
    val question: String = "",
    val hint: String = "",
    val inputType: ClarifyInputType = "",
    /** Used for inputType "choice" | "toggle" | "multi" */
    val options: List<ClarifyOption>? = null,
    /** Used for inputType "slider" */
    val slider: ClarifySliderConfig? = null,
    /** only asked while this holds (e.g. how often, only when pictures are wanted at all) */
    val showWhen: ClarifyCondition? = null,
    /** option pictures follow this question's answer (option.previews[answer]) */
    val previewFrom: String? = null,
)

@Serializable
data class ClarifySliderConfig(
    val min: Double = 0.0,
    val max: Double = 0.0,
    val step: Double = 0.0,
    val defaultValue: Double = 0.0,
    val unit: String = "",
    val zones: List<ClarifySliderZone> = emptyList(),
)

@Serializable
data class ClarifySliderZone(
    val min: Double = 0.0,
    val max: Double = 0.0,
    val label: String = "",
    val desc: String = "",
    val recommended: Boolean = false,
)

@Serializable
data class Clip(
    val type: String = "",
    val transform: LayerTransform? = null,
    val fit: String? = null,
    val filter: FilterSettings? = null,
    val transition: ClipTransition? = null,
    val animationIn: ClipAnimation? = null,
    val animationOut: ClipAnimation? = null,
    val zoom: List<ZoomKey>? = null,
    /** mirror left-right / top-bottom */
    val flipH: Boolean? = null,
    val flipV: Boolean? = null,
    val crop: CropRect? = null,
    /** default "normal" */
    val blend: BlendMode? = null,
    /** optional card/border frame when placed on an overlay track (e.g. PiP) */
    val frame: ImageFrame? = null,
    val motion: LoopMotion? = null,
    val chroma: ChromaKey? = null,
    val mask: ClipMask? = null,
    val id: String = "",
    val trackId: String = "",
    /** timeline start (s) */
    val start: Double = 0.0,
    /** timeline duration (s) */
    val duration: Double = 0.0,
    val name: String? = null,
    /** set by the AI so the user can see why it was added */
    val aiNote: String? = null,
    /** keyframes (optional: clips saved before keyframes have none) */
    val keys: Map<String, List<PropKey>>? = null,
    val assetId: String? = null,
    /** source in-point (s) */
    val trimStart: Double? = null,
    val speed: Double? = null,
    val volume: Double? = null,
    val muted: Boolean? = null,
    val fadeIn: Double? = null,
    val fadeOut: Double? = null,
    val role: String? = null,
    /** lower this clip while any video clip has speech audio */
    val duck: Boolean? = null,
    /** repeat the source when the clip is longer than the file (music beds) */
    val loop: Boolean? = null,
    val text: String? = null,
    val style: TextStyle? = null,
    /** words (substrings) drawn in style.highlightColor */
    val highlights: List<String>? = null,
    val emoji: String? = null,
    val size: Double? = null,
    val effect: EffectKind? = null,
    val intensity: Double? = null,
)

@Serializable
data class ClipAnimation(
    val type: AnimationType = "",
    val duration: Double = 0.0,
)

@Serializable
data class ClipMask(
    val shape: String = "",
    val x: Double = 0.0,
    val y: Double = 0.0,
    val w: Double = 0.0,
    val h: Double = 0.0,
    /** 0..1 soft edge */
    val feather: Double = 0.0,
    /** show everything except the shape */
    val invert: Boolean? = null,
)

@Serializable
data class ClipTemplate(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: TemplateCategory = "",
    val tags: List<String> = emptyList(),
    val aspectRatio: AspectRatio = "",
    val duration: Double = 0.0,
    val slotCount: Double = 0.0,
    val spec: TemplateSpec = TemplateSpec(),
    /** image URL (absolute, relative to the frontend, or data URL) */
    val cover: String = "",
    val previewVideo: String? = null,
    val author: TemplateAuthor = TemplateAuthor(),
    /** baht; 0 = free */
    val price: Double = 0.0,
    val uses: Double = 0.0,
    val saves: Double = 0.0,
    val source: TemplateSource = "",
    val status: String = "",
    /** Pro Pass usage count (royalty metric for template creators) */
    val proUses: Double? = null,
    /** credit cost for Free users to unlock a paid template without Pro */
    val creditPrice: Double? = null,
    val createdAt: String = "",
    /** the Edity team took it down: its author, and whoever opened it with credits before, still get it */
    val removedAt: String? = null,
)

@Serializable
data class ClipTransition(
    val type: TransitionType = "",
    val duration: Double = 0.0,
)

@Serializable
data class CloudProject(
    /** the project's own id */
    val id: String = "",
    val name: String = "",
    val aspectRatio: AspectRatio = "",
    /** seconds */
    val duration: Double = 0.0,
    /** a small picture (data URL) for lists */
    val thumb: String? = null,
    /** goes up by one with every save */
    val version: Double = 0.0,
    /** the device that saved it last, e.g. "iPhone" */
    val device: String = "",
    /** the save that made this version: a device that never heard back finds its own save here, and it is no conflict */
    val saveId: String = "",
    val keepFiles: Boolean = false,
    /** the user's own files it uses, and how many of them are kept here */
    val files: Double = 0.0,
    val filesKept: Double = 0.0,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class CloudProjectDetail(
    val project: CloudProject = CloudProject(),
    /** as it was saved: uploads have no `url`, no thumbnail and no AI upload in it. Left out when `have` is the version it is at */
    val data: Project? = null,
    val files: List<ProjectFile> = emptyList(),
)

@Serializable
data class CloudProjects(
    /** how many the plan keeps */
    val max: Double = 0.0,
    val items: List<CloudProject> = emptyList(),
    /** null when there is nothing after this page */
    val nextCursor: String? = null,
    /** how many there are in all, on every page */
    val total: Double = 0.0,
)

@Serializable
data class CompileStats(
    val originalDuration: Double = 0.0,
    val finalDuration: Double = 0.0,
    val segments: Double = 0.0,
    val captions: Double = 0.0,
    val texts: Double = 0.0,
    val sfx: Double = 0.0,
    val music: Double = 0.0,
    val zooms: Double = 0.0,
    val stickers: Double = 0.0,
    val effects: Double = 0.0,
    val images: Double? = null,
    /** how many of those are the user's own pictures */
    val ownPictures: Double? = null,
    /** secondary overlay video clips placed (PiP / cutaway / split) */
    val overlays: Double? = null,
)

@Serializable
data class ConfirmProduct(
    val key: String = "",
    val brand: String = "",
    val name: String = "",
    /** seconds into the source where it is first talked about */
    val at: Double = 0.0,
)

@Serializable
data class CreativeBrief(
    val refinedPrompt: String = "",
    val contentType: String = "",
    val product: CreativeBriefProduct = CreativeBriefProduct(),
    val audience: String = "",
    val platform: String = "",
    val aspectRatio: AspectRatio = "",
    val tone: String = "",
    val stylePreset: StylePreset = "",
    val pacing: CreativeBriefPacing = CreativeBriefPacing(),
    val hook: CreativeBriefHook = CreativeBriefHook(),
    val captions: CreativeBriefCaptions = CreativeBriefCaptions(),
    val overlays: CreativeBriefOverlays = CreativeBriefOverlays(),
    val audio: CreativeBriefAudio = CreativeBriefAudio(),
    val visual: CreativeBriefVisual = CreativeBriefVisual(),
    val compliance: CreativeBriefCompliance = CreativeBriefCompliance(),
    val assumptions: List<String> = emptyList(),
)

@Serializable
data class CreativeBriefAudio(
    val music: String = "",
    val musicVolume: Double = 0.0,
    val sfxDensity: String = "",
)

@Serializable
data class CreativeBriefCaptions(
    val enabled: Boolean = false,
    val mode: String = "",
    val preset: String = "",
    val highlightKeywords: List<String> = emptyList(),
    val maxCharsPerLine: Double = 0.0,
)

@Serializable
data class CreativeBriefCompliance(
    val disclosure: Boolean = false,
    val riskyClaimsToAvoid: List<String> = emptyList(),
)

@Serializable
data class CreativeBriefHook(
    val strategy: String = "",
    val titleIdeas: List<String> = emptyList(),
)

@Serializable
data class CreativeBriefOverlays(
    val titlePreset: String = "",
    val productHeaderPreset: String = "",
    val showPrice: Boolean = false,
    val cta: String = "",
)

@Serializable
data class CreativeBriefPacing(
    val targetDurationSec: Double = 0.0,
    val cutAggressiveness: String = "",
    val minSilenceToCutSec: Double = 0.0,
    val removeFillers: Boolean = false,
    val retakes: String = "",
)

@Serializable
data class CreativeBriefProduct(
    val name: String = "",
    val category: String = "",
    val keyBenefits: List<String> = emptyList(),
    val price: String = "",
    val promo: String = "",
)

@Serializable
data class CreativeBriefVisual(
    val filterPreset: String = "",
    val zoomFrequency: String = "",
    val transitions: String = "",
)

@Serializable
data class CreatorCard(
    val id: String = "",
    val handle: String = "",
    val name: String = "",
    val avatar: String? = null,
    /** one line under the name, e.g. "รีวิวสกินแคร์ผิวแพ้ง่าย พูดตรง" */
    val tagline: String = "",
    val bio: String = "",
    val city: String = "",
    val categories: List<MarketCategory> = emptyList(),
    val platforms: List<PlatformStat> = emptyList(),
    val rating: Double = 0.0,
    val reviewCount: Double = 0.0,
    val completedOrders: Double = 0.0,
    /** median hours to first reply */
    val responseHours: Double = 0.0,
    val verified: Boolean = false,
    val level: CreatorLevel = "",
    val styles: List<ContentStyle> = emptyList(),
    val dealTypes: List<DealType> = emptyList(),
    /** lowest price for one clip, baht; 0 = not stated */
    val rateFrom: Double = 0.0,
    /** open: taking work · limited: a few slots · closed: not now */
    val availability: String = "",
    /** seed data shown before real creators sign up */
    val demo: Boolean = false,
    /** up to three portfolio thumbnails */
    val samples: List<String> = emptyList(),
    /** 0-100 from finished orders on Edity; missing until there are enough of them (SCORE_MIN_ORDERS) */
    val score: Double? = null,
    /** the creator paid to be shown first; always labelled */
    val boosted: Boolean? = null,
    val serviceCount: Double = 0.0,
    /** the signed-in employer saved this creator */
    val saved: Boolean? = null,
)

@Serializable
data class CreatorContact(
    val line: String = "",
    val phone: String = "",
    val email: String = "",
)

@Serializable
data class CreatorMemory(
    val styles: List<StyleProfile> = emptyList(),
    /** running tallies from finished edits; the AI reads these as defaults */
    val habits: CreatorMemoryHabits = CreatorMemoryHabits(),
    /** things the user told us directly ("ไม่ชอบเพลงดัง") */
    val notes: List<String> = emptyList(),
    val events: List<MemoryEvent> = emptyList(),
    val updatedAt: String = "",
    /** false = paused: the AI neither reads this memory nor adds to it, so edits come out as if the creator were new. What is stored stays, and switching back on brings it all back. */
    val enabled: Boolean = false,
)

@Serializable
data class CreatorMemoryHabits(
    val edits: Double = 0.0,
    val avgSfxPct: Double? = null,
    val captionModes: Map<String, Double> = emptyMap(),
    val musicModes: Map<String, Double> = emptyMap(),
    val pacing: Map<String, Double> = emptyMap(),
)

@Serializable
data class CreatorProfile(
    val id: String = "",
    val userId: String? = null,
    val handle: String = "",
    val name: String = "",
    val bio: String = "",
    val city: String = "",
    val categories: List<MarketCategory> = emptyList(),
    val platforms: List<PlatformStat> = emptyList(),
    val rating: Double = 0.0,
    val reviewCount: Double = 0.0,
    val completedOrders: Double = 0.0,
    /** clients who hired this creator more than once */
    val repeatClients: Double = 0.0,
    /** median hours to first reply */
    val responseHours: Double = 0.0,
    val onTimePct: Double = 0.0,
    val verified: Boolean = false,
    val level: CreatorLevel = "",
    val portfolio: List<PortfolioItem> = emptyList(),
    val joinedAt: String = "",
    /** seed data shown before real creators sign up */
    val demo: Boolean = false,
    /** draft: only its owner sees it · published: employers can find it */
    val status: String = "",
    val avatar: String? = null,
    /** one line under the name, e.g. "รีวิวสกินแคร์ผิวแพ้ง่าย พูดตรง" */
    val tagline: String = "",
    val styles: List<ContentStyle> = emptyList(),
    val dealTypes: List<DealType> = emptyList(),
    /** lowest price for one clip, baht; 0 = not stated */
    val rateFrom: Double = 0.0,
    /** open: taking work · limited: a few slots · closed: not now */
    val availability: String = "",
    /** who watches: the creator fills this in from their own channel analytics */
    val audience: CreatorProfileAudience = CreatorProfileAudience(),
    /** customizable Live Media Kit settings */
    val mediaKit: MediaKitConfig? = null,
    /** Edity Score 0-100, sent once there are SCORE_MIN_ORDERS finished orders and a rating */
    val score: Double? = null,
)

@Serializable
data class CreatorProfileAudience(
    val femalePct: Double? = null,
    val ages: List<AgeGroup>? = null,
    val note: String? = null,
)

@Serializable
data class CreatorService(
    val id: String = "",
    val creatorId: String = "",
    val title: String = "",
    val category: MarketCategory = "",
    val platforms: List<SocialPlatform> = emptyList(),
    val cover: String = "",
    val description: String = "",
    val packages: List<ServicePackage> = emptyList(),
    val faq: List<CreatorServiceFaq> = emptyList(),
    val rating: Double = 0.0,
    val reviewCount: Double = 0.0,
    val orders: Double = 0.0,
    val createdAt: String = "",
    /** draft: only its owner sees it · paused: hidden for now · published: listed */
    val status: String = "",
    /** the Edity team took it down, whatever `status` says: only its owner still gets it (REMOVED_NOTES) */
    val removedAt: String? = null,
)

@Serializable
data class CreatorServiceFaq(
    val q: String = "",
    val a: String = "",
)

@Serializable
data class CreatorTaxInfo(
    val fullName: String = "",
    val taxId: String = "",
    val address: String = "",
    val promptPayId: String = "",
    val bankName: String = "",
    val bankAccount: String = "",
)

@Serializable
data class CreatorVideo(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    /** poster image */
    val thumb: String? = null,
    val bytes: Double = 0.0,
    /** seconds */
    val duration: Double = 0.0,
    val width: Double = 0.0,
    val height: Double = 0.0,
    /** upload: sent from the device · edity: saved from the Edity editor / AI Studio */
    val source: String = "",
    /** the Edity project behind the clip (only in GET /v1/hub/videos/:id; lists carry `hasProject`) */
    val projectJson: Map<String, JsonElement>? = null,
    val hasProject: Boolean? = null,
    val aspectRatio: String? = null,
    val parentVideoId: String? = null,
    val variantLabel: String? = null,
    val createdAt: String = "",
)

@Serializable
data class CreditEntry(
    val id: String = "",
    val at: String = "",
    /** "clip" | "revise" | "image" | "template" | "style" | "match" | "script" | "hooks" | "lemon8" | "writing" | "grant" | "other" */
    val what: String = "",
    /** whole credits: negative = used, positive = added */
    val credits: Double = 0.0,
    /** trial account: counted but not taken */
    val free: Boolean = false,
    val note: String? = null,
)

@Serializable
data class CreditPack(
    val id: String = "",
    val name: String = "",
    val priceThb: Double = 0.0,
    /** all the credits the buyer gets, bonus included */
    val credits: Double = 0.0,
    val bonus: Double = 0.0,
)

@Serializable
data class CreditSummary(
    val credits: Double = 0.0,
    val status: UserStatus = "",
    /** trial accounts use the AI without credits */
    val free: Boolean = false,
    /** what typical work costs, in credits (measured averages, for "about N credits" hints) */
    val typical: CreditSummaryTypical = CreditSummaryTypical(),
    /** percentage discount active Pro Plan members get on Pro-mode AI runs (0–50) */
    val proDiscountPct: Double? = null,
    /** set when the request named a run: whole credits that run has used so far */
    val runSpent: Double? = null,
)

@Serializable
data class CreditSummaryTypical(
    val clip: Double = 0.0,
    val clipWithReference: Double = 0.0,
    val revise: Double = 0.0,
    val image: Double = 0.0,
    val template: Double = 0.0,
    val tiers: Map<String, TierTypicalCredits>? = null,
)

@Serializable
data class CropRect(
    val left: Double = 0.0,
    val top: Double = 0.0,
    val right: Double = 0.0,
    val bottom: Double = 0.0,
)

@Serializable
data class CurvePoint(
    val x: Double = 0.0,
    val y: Double = 0.0,
)

@Serializable
data class DealInvite(
    val id: String = "",
    val token: String = "",
    val title: String = "",
    val clientName: String = "",
    val price: Double = 0.0,
    val days: Double = 0.0,
    val revisions: Double = 0.0,
    val deliverables: List<String> = emptyList(),
    val note: String = "",
    val sparkAdsDays: Double = 0.0,
    val editableHandoff: Boolean = false,
    val sendsProduct: Boolean = false,
    val termsText: String = "",
    val status: String = "",
    val orderId: String? = null,
    val expiresAt: String = "",
    val createdAt: String = "",
    val creator: CreatorCard? = null,
)

@Serializable
data class DeletedProject(
    val ok: Boolean = false,
    /** asset ids the clips in the video library were cut from: these files stay on the device, so a clip still opens as a project */
    val inClips: List<String> = emptyList(),
)

@Serializable
data class EditApplyAnswer(
    val project: Project = Project(),
    /** 0 = nothing matched */
    val applied: Double = 0.0,
    val warnings: List<String> = emptyList(),
)

@Serializable
data class EditApplyRequest(
    val project: Project = Project(),
    val patches: List<RevisePatch> = emptyList(),
)

@Serializable
data class EditCheckAnswer(
    /** the plan without what the editor cannot run */
    val script: EditScript = EditScript(),
    /** what was taken out */
    val errors: List<String> = emptyList(),
    /** everything a reviewer should look at, `errors` included */
    val findings: List<String> = emptyList(),
    /** for the user, when the review is skipped */
    val warnings: List<String> = emptyList(),
    /** whether to send the plan to /v1/ai/review */
    val review: Boolean = false,
)

@Serializable
data class EditCheckRequest(
    val project: Project = Project(),
    val script: EditScript = EditScript(),
    val understanding: List<AssetUnderstanding>? = null,
    val brief: CreativeBrief? = null,
    val preferences: UserPreferences? = null,
    val pictures: List<EditPicture>? = null,
    val overlays: List<EditOverlay>? = null,
    val tier: AITier? = null,
)

@Serializable
data class EditCompileAnswer(
    val project: Project = Project(),
    /** what was really compiled */
    val script: EditScript = EditScript(),
    val stats: CompileStats = CompileStats(),
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    /** the product name stays up the whole clip: send it with the next cut */
    val holdCards: Boolean = false,
)

@Serializable
data class EditCompileRequest(
    val project: Project = Project(),
    /** main clips in order, used when the main track is empty */
    val assetIds: List<String>? = null,
    val script: EditScript = EditScript(),
    val understanding: List<AssetUnderstanding>? = null,
    val brief: CreativeBrief = CreativeBrief(),
    val style: StyleDNA? = null,
    /** the user's own words, answers they typed included */
    val prompt: String? = null,
    /** `holdCards` of the cut before this one */
    val holdCards: Boolean? = null,
    val pictures: List<EditPicture>? = null,
    val overlays: List<EditOverlay>? = null,
)

@Serializable
data class EditContextAnswer(
    val context: JsonElement = JsonNull,
)

@Serializable
data class EditFillRequest(
    val project: Project = Project(),
    val fills: List<EditFillRequestFill> = emptyList(),
)

@Serializable
data class EditFillRequestFill(
    val clipId: String = "",
    val asset: MediaAsset = MediaAsset(),
)

@Serializable
data class EditLocalAnswer(
    val brief: CreativeBrief = CreativeBrief(),
    val script: EditScript = EditScript(),
)

@Serializable
data class EditOpeningsRequest(
    val clip: MediaAsset = MediaAsset(),
    /** the editable project of the clip, for picks that only change the words */
    val project: Project? = null,
    /** `to` ≤ `from`: no line of the clip is moved to the front */
    val picks: List<EditOpeningsRequestPick> = emptyList(),
)

@Serializable
data class EditOpeningsRequestPick(
    val headline: String = "",
    val from: Double = 0.0,
    val to: Double = 0.0,
    val name: String = "",
)

@Serializable
data class EditOverlay(
    val id: String = "",
    val name: String = "",
    val duration: Double = 0.0,
    val userPrompt: String? = null,
    val info: OverlayClipInfo? = null,
)

@Serializable
data class EditPicture(
    val id: String = "",
    val name: String = "",
    val userPrompt: String? = null,
    val info: PictureInfo? = null,
)

@Serializable
data class EditProjectAnswer(
    val project: Project = Project(),
)

@Serializable
data class EditProjectsAnswer(
    val projects: List<Project> = emptyList(),
)

@Serializable
data class EditScript(
    val version: Double = 0.0,
    val summary: String = "",
    val aspectRatio: AspectRatio = "",
    val filterPreset: String = "",
    val sourceVolume: Double = 0.0,
    val segments: List<PlanSegment> = emptyList(),
    val ops: List<PlanOp> = emptyList(),
    /** texts burned into the footage that may not be in the cut; the compiler takes their time out (cut-text.ts) */
    val cutTexts: List<EditScriptCutText>? = null,
    val review: EditScriptReview? = null,
    /** the user's pictures the plan leaves out, each with a reason the creator will read */
    val skippedPictures: List<EditScriptSkippedPicture>? = null,
    /** secondary overlay video clips the plan leaves out, each with a reason */
    val skippedOverlays: List<EditScriptSkippedOverlay>? = null,
)

@Serializable
data class EditScriptCutText(
    val assetId: String = "",
    val start: Double = 0.0,
    val end: Double = 0.0,
    val text: String = "",
)

@Serializable
data class EditScriptReview(
    val issues: List<String> = emptyList(),
    val fixes: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
)

@Serializable
data class EditScriptSkippedOverlay(
    val overlayId: String = "",
    val reason: String = "",
)

@Serializable
data class EditScriptSkippedPicture(
    val pictureId: String = "",
    val reason: String = "",
)

@Serializable
data class EditTakesAnswer(
    val ranges: List<EditTakesAnswerRange> = emptyList(),
    val projects: List<Project> = emptyList(),
)

@Serializable
data class EditTakesAnswerRange(
    val from: Double = 0.0,
    val to: Double = 0.0,
)

@Serializable
data class EditTakesRequest(
    val take: MediaAsset = MediaAsset(),
    /** where the takes are in the file; left out = three takes, split at the longest pauses in `silences` */
    val ranges: List<EditTakesRequestRange>? = null,
    val silences: List<TimeSpan>? = null,
    /** what is said in `take`, for captions */
    val lines: List<SpokenLine>? = null,
    val headlines: List<String>? = null,
    val body: MediaAsset = MediaAsset(),
    val bodyFrom: Double = 0.0,
    val name: String = "",
)

@Serializable
data class EditTakesRequestRange(
    val from: Double = 0.0,
    val to: Double = 0.0,
)

@Serializable
data class EditTemplateAnswer(
    val project: Project = Project(),
    val slots: List<EmptySlot> = emptyList(),
)

@Serializable
data class EditTimelineAnswer(
    val timeline: JsonElement = JsonNull,
)

@Serializable
data class EditUnderstandingAnswer(
    val understanding: List<AssetUnderstanding> = emptyList(),
    val products: List<ConfirmProduct> = emptyList(),
)

@Serializable
data class EditUnderstandingRequest(
    val assets: List<EditUnderstandingRequestAsset> = emptyList(),
    /** the products as the user corrected them, `key` unchanged */
    val productFixes: List<ConfirmProduct>? = null,
)

@Serializable
data class EditUnderstandingRequestAsset(
    val assetId: String = "",
    val assetName: String = "",
    val duration: Double = 0.0,
    /** quiet stretches the app measured */
    val signalSilences: List<TimeSpan> = emptyList(),
    /** one per analysed window; null = that window failed */
    val parts: List<EditUnderstandingRequestAssetPart> = emptyList(),
)

@Serializable
data class EditUnderstandingRequestAssetPart(
    val win: TimeSpan = TimeSpan(),
    val analysis: ChunkAnalysis? = null,
)

@Serializable
data class EmployerOverview(
    val jobsOpen: Double = 0.0,
    /** offers on the employer's open posts that are still unanswered */
    val proposalsNew: Double = 0.0,
    val ordersActive: Double = 0.0,
    /** orders waiting for the employer (pay, check a draft, confirm a post) */
    val ordersToDo: Double = 0.0,
    val saved: Double = 0.0,
)

@Serializable
data class EmployerPlanInfo(
    val id: EmployerPlanId = "",
    val name: String = "",
    val priceThb: Double = 0.0,
    val buyerFeePct: Double = 0.0,
    val aiMatchesPerMonth: Double = 0.0,
    val maxCreatorsPerCampaign: Double = 0.0,
    val features: List<String> = emptyList(),
)

@Serializable
data class EmployerProfile(
    val contactName: String = "",
    val contactLine: String = "",
    val contactPhone: String = "",
    val plan: EmployerPlanId? = null,
    val planUntil: String? = null,
    val taxId: String? = null,
    val taxAddress: String? = null,
    val id: String = "",
    val name: String = "",
    val kind: EmployerKind = "",
    val logo: String? = null,
    val about: String = "",
    val categories: List<MarketCategory> = emptyList(),
    val website: String = "",
    /** link to the shop: TikTok Shop, Shopee, Lazada, LINE OA… */
    val shopUrl: String = "",
    val city: String = "",
    val verified: Boolean = false,
    val createdAt: String = "",
    val jobsPosted: Double = 0.0,
    val hires: Double = 0.0,
)

@Serializable
data class EmployerPublic(
    val id: String = "",
    val name: String = "",
    val kind: EmployerKind = "",
    val logo: String? = null,
    val about: String = "",
    val categories: List<MarketCategory> = emptyList(),
    val website: String = "",
    /** link to the shop: TikTok Shop, Shopee, Lazada, LINE OA… */
    val shopUrl: String = "",
    val city: String = "",
    val verified: Boolean = false,
    val createdAt: String = "",
    val jobsPosted: Double = 0.0,
    val hires: Double = 0.0,
)

@Serializable
data class EmptySlot(
    val clipId: String = "",
    val index: Double = 0.0,
    val label: String = "",
    val hint: String = "",
    val duration: Double = 0.0,
)

@Serializable
data class ExistingTextRegion(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val text: String = "",
    val region: String = "",
)

@Serializable
data class FilterSettings(
    val preset: String = "",
    val brightness: Double = 0.0,
    val contrast: Double = 0.0,
    val saturation: Double = 0.0,
    val temperature: Double = 0.0,
    val blur: Double = 0.0,
    val vignette: Double = 0.0,
    /** colour wheel turn in degrees, -180..180 (0 = unchanged) */
    val hue: Double? = null,
    /** -1..1 (green..magenta), 0 = unchanged */
    val tint: Double? = null,
    /** 0..1, lifts the darkest tones for a washed film look */
    val fade: Double? = null,
    /** -1..1: darkens or lifts the bright tones (0 = unchanged) */
    val highlights: Double? = null,
    /** -1..1: darkens or lifts the dark tones (0 = unchanged) */
    val shadows: Double? = null,
    /** 0..1 */
    val sharpen: Double? = null,
    /** 0..1 film grain */
    val grain: Double? = null,
    /** master tone curve from (0,0) to (1,1), x ascending; absent = a straight line */
    val curve: List<CurvePoint>? = null,
    /** shifts for one colour family at a time */
    val hsl: Map<String, HueShift>? = null,
)

@Serializable
data class FinanceSummary(
    val year: Double = 0.0,
    /** years that have at least one item, newest first */
    val years: List<Double> = emptyList(),
    val isPro: Boolean = false,
    val grossThb: Double = 0.0,
    val whtThb: Double = 0.0,
    val netThb: Double = 0.0,
    val pendingThb: Double = 0.0,
    val paidCount: Double = 0.0,
    val pendingCount: Double = 0.0,
    /** the year's items that carry money, newest first */
    val items: List<PlannerItem> = emptyList(),
    /** posted 15-29 days ago and still not paid */
    val overdue15: List<PlannerItem> = emptyList(),
    /** 30 days or more */
    val overdue30: List<PlannerItem> = emptyList(),
    /** Pro only (empty on the free plan) */
    val byMonth: List<FinanceSummaryByMonth> = emptyList(),
    val byBrand: List<FinanceSummaryByBrand> = emptyList(),
    val taxInfo: CreatorTaxInfo = CreatorTaxInfo(),
    /** what Edity owes now and what it paid in `year`, newest first; the first page of GET /v1/hub/finance/payouts?year= */
    val payouts: List<Payout> = emptyList(),
    val payoutsPage: PageInfo = PageInfo(),
    /** what Edity paid into the account in `year`, after tax */
    val fromEdityThb: Double = 0.0,
)

@Serializable
data class FinanceSummaryByBrand(
    val brand: String = "",
    val deals: Double = 0.0,
    val total: Double = 0.0,
    val paid: Double = 0.0,
    val waiting: Double = 0.0,
    val lastAt: String = "",
    val avgPayDays: Double? = null,
)

@Serializable
data class FinanceSummaryByMonth(
    val month: String = "",
    val gross: Double = 0.0,
    val wht: Double = 0.0,
    val net: Double = 0.0,
)

@Serializable
data class HandleCheck(
    val ok: Boolean = false,
    /** why not, in words to show beside the field */
    val message: String? = null,
)

@Serializable
data class HookPick(
    val label: String = "",
    /** why this moment stops the scroll */
    val reason: String = "",
    val from: Double = 0.0,
    val to: Double = 0.0,
    /** words for the first seconds, on screen */
    val headline: String = "",
)

@Serializable
data class HookPicks(
    val picks: List<HookPick> = emptyList(),
)

@Serializable
data class HubOverview(
    val profile: HubOverviewProfile = HubOverviewProfile(),
    val services: HubOverviewServices = HubOverviewServices(),
    /** offers sent to job posts that have no answer yet */
    val proposalsWaiting: Double = 0.0,
    /** orders in progress where this account is the creator */
    val ordersActive: Double = 0.0,
    /** of those, the ones waiting for the creator (send a draft, fix it, post) */
    val ordersToDo: Double = 0.0,
    /** open job posts in the creator's categories */
    val jobsForMe: Double = 0.0,
    /** campaigns that asked this creator to join and are waiting for an answer */
    val invitesNew: Double = 0.0,
    /** brands that wrote through the media kit and have not been answered */
    val inquiriesNew: Double = 0.0,
    /** posted work that is 15 days or more past its date and still not paid */
    val overduePayments: Double = 0.0,
)

@Serializable
data class HubOverviewProfile(
    val status: String = "",
    val missing: List<String> = emptyList(),
    val handle: String? = null,
)

@Serializable
data class HubOverviewServices(
    val published: Double = 0.0,
    val draft: Double = 0.0,
)

@Serializable
data class HubProfile(
    /** absent until the account starts a creator profile */
    val creator: CreatorProfile? = null,
    val contact: CreatorContact = CreatorContact(),
    /** fields still needed before publishing: "name" | "bio" | "categories" | "platforms" */
    val missing: List<String> = emptyList(),
)

@Serializable
data class HueShift(
    /** -1..1, turns the colour toward its neighbours (1 = 30 degrees) */
    val hue: Double = 0.0,
    /** -1..1 */
    val sat: Double = 0.0,
    /** -1..1 */
    val lum: Double = 0.0,
)

@Serializable
data class IllustrationPrefs(
    val use: Boolean = false,
    val look: ImageLook = "",
    val frame: ImageFrame = "",
    /** how often: few = 1-3 per clip, some = when a new thing is named, many = most talking points */
    val density: String = "",
    /** kinds of things to illustrate, e.g. ingredient, product */
    val subjects: List<String> = emptyList(),
)

@Serializable
data class ImageCredit(
    val source: String = "",
    val title: String = "",
    val creator: String = "",
    /** e.g. "CC BY 4.0", "CC0", or "AI-generated" */
    val license: String = "",
    val licenseUrl: String? = null,
    val pageUrl: String? = null,
    /** what the AI was asked to draw, or what was searched for */
    val query: String? = null,
    /** the look it was made in (photo-cutout, cartoon…) */
    val look: String? = null,
)

@Serializable
data class JobPost(
    val id: String = "",
    val ownerId: String = "",
    val brandName: String = "",
    val title: String = "",
    val body: String = "",
    val category: MarketCategory = "",
    val platforms: List<SocialPlatform> = emptyList(),
    val budgetMin: Double = 0.0,
    val budgetMax: Double = 0.0,
    val deliverables: List<String> = emptyList(),
    val followerMin: Double = 0.0,
    /** YYYY-MM-DD */
    val due: String = "",
    val status: String = "",
    val proposalCount: Double = 0.0,
    val createdAt: String = "",
    /** pictures of the post, up to JOB_IMAGES_MAX, in the order the poster put them (POST /v1/uploads kind "image") */
    val images: List<String> = emptyList(),
    /** who is hiring, for the head of the post */
    val employer: JobPostEmployer? = null,
    /** the signed-in creator already sent an offer */
    val applied: Boolean? = null,
    val dealType: DealType = "",
    /** a clip showing the kind of work wanted */
    val referenceUrl: String? = null,
    val creatorsWanted: Double = 0.0,
    /** how the brand will reuse the clip, e.g. "ยิงแอด 30 วัน"; empty = organic post only */
    val usageRights: String = "",
    /** the brand sends the product to the creator */
    val sendsProduct: Boolean = false,
    val goal: CampaignGoal? = null,
    val smartBrief: Map<String, JsonElement>? = null,
    val evergreen: Boolean? = null,
    val threeHooks: Boolean? = null,
    val sparkAdsDays: Double? = null,
    val editableHandoff: Boolean? = null,
    val agreementText: String? = null,
    /** paid to be shown first (7 days); always labelled */
    val featured: Boolean? = null,
    val featuredUntil: String? = null,
    /** set when the post recruits for a campaign: everyone who applies joins its tracker */
    val campaignId: String? = null,
    /** the campaign runs on a prepaid pack: every creator gets this much, and an offer cannot change it (GET /jobs/:id) */
    val fixedPrice: Double? = null,
    /** the Edity team took it down, whatever `status` says: only its owner still gets it, and nobody can be hired from it */
    val removedAt: String? = null,
)

@Serializable
data class JobPostEmployer(
    val id: String = "",
    val name: String = "",
    val verified: Boolean = false,
    val kind: EmployerKind = "",
    val logo: String? = null,
)

@Serializable
data class JobTextDraft(
    val title: String = "",
    val body: String = "",
    val category: MarketCategory? = null,
    val platforms: List<SocialPlatform> = emptyList(),
    val deliverables: List<String> = emptyList(),
    val budgetMin: Double? = null,
    val budgetMax: Double? = null,
    val creatorsWanted: Double? = null,
    val followerMin: Double? = null,
    /** YYYY-MM-DD */
    val due: String? = null,
    val dealType: DealType? = null,
    val sendsProduct: Boolean? = null,
)

@Serializable
data class KeepFileRequest(
    val assetId: String = "",
    /** the address the upload answered with */
    val url: String = "",
    val name: String? = null,
)

@Serializable
data class LayerTransform(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val scale: Double = 0.0,
    val rotation: Double = 0.0,
    val opacity: Double = 0.0,
)

@Serializable
data class Lemon8Copy(
    val coverTitle: String = "",
    val caption: String = "",
    val tags: List<String> = emptyList(),
)

@Serializable
data class LibrarySound(
    val id: String = "",
    val kind: SoundKind = "",
    val label: String = "",
    val url: String = "",
    val duration: Double = 0.0,
    /** what it sounds like + when an editor would use it — the AI planner reads this */
    val use: String = "",
    val tags: List<String> = emptyList(),
    /** music only */
    val bpm: Double? = null,
    val energy: String? = null,
)

@Serializable
data class LoopMotion(
    val type: LoopMotionType = "",
    /** 0..1, how far it moves */
    val amount: Double = 0.0,
    /** cycles per second */
    val speed: Double = 0.0,
)

@Serializable
data class Marker(
    val id: String = "",
    /** seconds */
    val t: Double = 0.0,
    val label: String? = null,
)

@Serializable
data class MatchRequest(
    val brief: String = "",
    val category: MarketCategory? = null,
    val platform: SocialPlatform? = null,
    /** most the employer will pay one creator, baht */
    val budgetMax: Double? = null,
    val followerMin: Double? = null,
    val dealType: DealType? = null,
)

@Serializable
data class MatchResponse(
    val results: List<MatchResult> = emptyList(),
    /** how many published creators were compared */
    val considered: Double = 0.0,
    /** ai: the model read the brief · rules: ranked by category, platform, followers and price only */
    val by: String = "",
    /** how the brief was understood, in one sentence */
    val summary: String? = null,
    /** why the model did not read the brief: out of credits, or the AI could not be reached */
    val fallback: String? = null,
)

@Serializable
data class MatchResult(
    val creator: CreatorCard = CreatorCard(),
    /** 0–100: how well this creator fits the brief */
    val score: Double = 0.0,
    /** two or three short reasons, each tied to something in the profile */
    val reasons: List<String> = emptyList(),
    /** something to check before hiring, when there is one */
    val caution: String? = null,
)

@Serializable
data class MediaAsset(
    val id: String = "",
    val kind: MediaKind = "",
    val name: String = "",
    /** object URL (uploads) or /public path (library) */
    val url: String = "",
    /** seconds; 0 for images */
    val duration: Double = 0.0,
    val width: Double? = null,
    val height: Double? = null,
    val hasAudio: Boolean? = null,
    /** "placeholder" = an empty template slot waiting for the user's footage */
    val source: String = "",
    /** template slot this placeholder stands for */
    val slot: MediaAssetSlot? = null,
    /** library id for SFX / music, so plans can refer to it */
    val libraryId: String? = null,
    /** small JPEG data URL used in the media bin */
    val thumbnail: String? = null,
    /** set when the file has been uploaded to Gemini for analysis */
    val gemini: MediaAssetGemini? = null,
    /** pictures found by the image tool: where they came from and how to credit them */
    val credit: ImageCredit? = null,
    /** a picture the user gave Edity to place: what was read from it (kept, so planning again reads nothing again) */
    val picture: PictureInfo? = null,
    /** a secondary overlay video clip the user gave Edity to place: what was read from it */
    val overlay: OverlayClipInfo? = null,
    /** optional placement/usage instruction typed by the user when uploading this picture or overlay video */
    val userPrompt: String? = null,
)

@Serializable
data class MediaAssetGemini(
    val uri: String = "",
    val mimeType: String = "",
    val name: String = "",
    val uploadedAt: Double = 0.0,
)

@Serializable
data class MediaAssetSlot(
    val index: Double = 0.0,
    val label: String = "",
    val hint: String = "",
)

@Serializable
data class MediaInquiry(
    val id: String = "",
    val creatorId: String = "",
    val brandName: String = "",
    val contact: String = "",
    val budget: Double = 0.0,
    val message: String = "",
    val status: String = "",
    val plannerItemId: String? = null,
    val createdAt: String = "",
)

@Serializable
data class MediaKitConfig(
    val theme: String = "",
    val accent: String = "",
    val layout: String = "",
    val headline: String = "",
    val showRateCard: Boolean = false,
    val showStats: Boolean = false,
    val showInquiry: Boolean = false,
    val featuredIds: List<String> = emptyList(),
)

@Serializable
data class MemoryEvent(
    val id: String = "",
    val at: String = "",
    val kind: MemoryEventKind = "",
    val text: String = "",
)

@Serializable
data class Notice(
    val id: String = "",
    val at: String = "",
    /** takedown: taken down. restore: put back after the owner had read that it was taken down */
    val kind: String = "",
    val target: RemovableTarget = "",
    /** what it was called */
    val title: String = "",
    val reason: ReportReason? = null,
    /** where its owner finds it in the web app */
    val path: String? = null,
)

@Serializable
data class Order(
    val id: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val serviceId: String? = null,
    val jobId: String? = null,
    val proposalId: String? = null,
    val title: String = "",
    val packageName: String = "",
    val deliverables: List<String> = emptyList(),
    /** agreed price the creator quoted */
    val price: Double = 0.0,
    /** service fee added for the buyer */
    val buyerFee: Double = 0.0,
    /** service fee deducted from the creator's payout */
    val creatorFee: Double = 0.0,
    val days: Double = 0.0,
    val revisionsAllowed: Double = 0.0,
    val revisionsUsed: Double = 0.0,
    val status: OrderStatus = "",
    /** when the next automatic step happens if the buyer does nothing */
    val autoAt: String? = null,
    val events: List<OrderEvent> = emptyList(),
    val deliveries: List<OrderDelivery> = emptyList(),
    val messages: List<OrderMessage> = emptyList(),
    /** `removedAt`: the Edity team took it down, and only the buyer who wrote it still gets it */
    val review: OrderReview? = null,
    /** contact details unlock once the order is paid (like Fastwork) */
    val contactUnlocked: Boolean = false,
    /** the creator brought this client to Edity (FEES.byocPct instead of the normal fees) */
    val isByoc: Boolean? = null,
    /** the buyer also gets the editable Edity project (+FEES.editableHandoffThb) */
    val editableHandoff: Boolean? = null,
    /** the project itself; only in GET /orders/:id, and for the buyer only once the draft is approved */
    val editableProject: Map<String, JsonElement>? = null,
    /** a project is attached (also while the buyer cannot open it yet) */
    val hasProject: Boolean? = null,
    /** how long the brand may run the clip as an ad, days; 0 = no ad rights */
    val sparkAdsDays: Double? = null,
    /** TikTok Spark Ads authorization code submitted by creator */
    val sparkCode: String? = null,
    /** linked Client Draft Review Portal token */
    val reviewToken: String? = null,
    /** product shipment tracking number & carrier */
    val trackingNo: String? = null,
    val carrier: String? = null,
    val productReceivedAt: String? = null,
    /** the buyer sends a product first: the deadline starts when the creator has it */
    val sendsProduct: Boolean? = null,
    /** when the first draft is due; set once the clock has started */
    val dueAt: String? = null,
    /** the one-page agreement both sides accept before work starts */
    val termsText: String? = null,
    val buyerAgreedAt: String? = null,
    val creatorAgreedAt: String? = null,
    /** the payment that holds this order's money; missing on sample orders */
    val paymentId: String? = null,
    /** false = an ad-only clip: approving the draft finishes the work, no post link needed */
    val needsPost: Boolean? = null,
    /** number of the tax invoice Edity's accounts issued for it, once there is one */
    val taxInvoiceNo: String? = null,
    val campaignId: String? = null,
    /** one side blocked the other: `messages` is empty and nobody can write; the work itself goes on */
    val chatClosed: Boolean? = null,
    /** the block is the viewer's own: DELETE /v1/safety/blocks/:id opens the chat again */
    val blockId: String? = null,
    /** not paid yet, and the service or job post it came from was taken down by the Edity team: it can only be cancelled */
    val sourceRemoved: Boolean? = null,
    val createdAt: String = "",
)

@Serializable
data class OrderCounts(
    /** the next step is theirs */
    val waiting: Double = 0.0,
    /** running, and the next step is the other side's or Edity's */
    val moving: Double = 0.0,
    /** completed, cancelled or refunded, with nothing left to hand over */
    val done: Double = 0.0,
    val buying: Double = 0.0,
    val selling: Double = 0.0,
)

@Serializable
data class OrderDelivery(
    val at: String = "",
    val kind: String = "",
    val link: String = "",
    val note: String = "",
)

@Serializable
data class OrderEvent(
    val at: String = "",
    val status: OrderStatus = "",
    val by: OrderParty = "",
    val note: String? = null,
)

@Serializable
data class OrderMessage(
    val id: String = "",
    val at: String = "",
    val from: OrderParty = "",
    val text: String = "",
    /** the Edity team took it down: the other side does not get it any more, only whoever wrote it */
    val removedAt: String? = null,
)

@Serializable
data class OrderReview(
    val id: String = "",
    val orderId: String = "",
    val serviceId: String? = null,
    val creatorId: String = "",
    val buyerName: String = "",
    val rating: Double = 0.0,
    /** the four sub-scores buyers give (1–5) */
    val scores: OrderReviewScores = OrderReviewScores(),
    val text: String = "",
    val at: String = "",
    /** the Edity team took it down: only whoever wrote it still gets it, and it counts in no average */
    val removedAt: String? = null,
)

@Serializable
data class OrderReviewScores(
    val response: Double = 0.0,
    val service: Double = 0.0,
    val skill: Double = 0.0,
    val value: Double = 0.0,
)

@Serializable
data class OrdersPage(
    val counts: OrderCounts = OrderCounts(),
    val items: List<Order> = emptyList(),
    /** null when there is nothing after this page */
    val nextCursor: String? = null,
    /** how many there are in all, on every page */
    val total: Double = 0.0,
)

@Serializable
data class OverlayClipInfo(
    /** one line a creator can read: what this clip shows (< 60 chars, no emoji) */
    val description: String = "",
    /** concrete action/scenes visible in the clip (1-2 sentences) */
    val shows: String = "",
    /** best highlight start inside the overlay clip (seconds) */
    val bestStart: Double = 0.0,
    /** best highlight end inside the overlay clip (seconds) */
    val bestEnd: Double = 0.0,
    val orientation: String = "",
    val suggestedPlacement: OverlayLayout = "",
    /** short Thai cue of when it could fit */
    val suggestedMoment: String = "",
    /** optional placement/usage instruction typed by the user on upload (highest priority!) */
    val userPrompt: String? = null,
)

@Serializable
data class PageInfo(
    /** null when there is nothing after this page */
    val nextCursor: String? = null,
    /** how many there are in all, on every page */
    val total: Double = 0.0,
)

@Serializable
data class PaymentCatalog(
    val mode: PaymentMode = "",
    val accountName: String = "",
    val creditPacks: List<CreditPack> = emptyList(),
    val proPlan: PlanInfo = PlanInfo(),
    val employerPlans: List<EmployerPlanInfo> = emptyList(),
    val ugcPacks: List<UgcPackDef> = emptyList(),
    val addons: List<PaymentCatalogAddon> = emptyList(),
    /** set only when the company behind Edity can issue a Thai tax invoice */
    val taxInvoice: Boolean = false,
)

@Serializable
data class PaymentCatalogAddon(
    val kind: String = "",
    val name: String = "",
    val priceThb: Double = 0.0,
    val days: Double = 0.0,
)

@Serializable
data class PaymentOrder(
    val id: String = "",
    val kind: PaymentKind = "",
    val itemId: String = "",
    val label: String = "",
    val amountThb: Double = 0.0,
    val creditsGrant: Double = 0.0,
    val status: PaymentStatus = "",
    val provider: String = "",
    val mode: PaymentMode = "",
    /** PromptPay QR text; empty when there is nothing to scan (test, closed, already paid) */
    val qrPayload: String = "",
    /** the name the bank app should show before the buyer confirms */
    val accountName: String = "",
    val createdAt: String = "",
    /** the QR should not be paid after this */
    val expiresAt: String? = null,
    val paidAt: String? = null,
    /** why a slip was turned down */
    val note: String? = null,
)

@Serializable
data class Payout(
    val id: String = "",
    val source: String = "",
    val ref: String = "",
    val label: String = "",
    val grossThb: Double = 0.0,
    val feeThb: Double = 0.0,
    val netThb: Double = 0.0,
    /** withheld tax, filled in when it is paid */
    val whtThb: Double = 0.0,
    val status: String = "",
    val createdAt: String = "",
    val paidAt: String? = null,
    val transferRef: String? = null,
)

@Serializable
data class PictureInfo(
    /** one line a creator can read: what this picture is */
    val description: String = "",
    /** what is in it, concretely */
    val shows: String = "",
    /** words readable in the picture, "" when there are none */
    val text: String = "",
    val kind: PictureKind = "",
    /** from the pixel size, not from the model */
    val orientation: String = "",
    /** still clear at a fifth of the screen width (one plain subject, no small print) */
    val readsSmall: Boolean = false,
    /** where the subject is inside the picture, 0-100 from the left / from the top (crops keep it in view) */
    val focusX: Double = 0.0,
    val focusY: Double = 0.0,
    /** optional placement/usage instruction typed by the user on upload (highest priority!) */
    val userPrompt: String? = null,
)

@Serializable
data class PlanInfo(
    val id: PlanId = "",
    val name: String = "",
    /** baht per month; 0 = free */
    val priceThb: Double = 0.0,
    /** credits added at the start of every paid month */
    val monthlyCredits: Double = 0.0,
    /** video storage, bytes */
    val storageBytes: Double = 0.0,
    /** largest single video, bytes */
    val maxVideoBytes: Double = 0.0,
    /** max clips kept in video library */
    val maxVideos: Double? = null,
    /** max saved StyleDNA profiles (purchased Style Packs do not count against this) */
    val styleLimit: Double? = null,
    /** marketplace creator fee percentage */
    val creatorFeePct: Double? = null,
    /** Pro AI mode discount percentage */
    val proAiDiscountPct: Double? = null,
    /** Client Draft Review links allowed per month (-1 = unlimited) */
    val reviewLinksPerMonth: Double? = null,
    /** AI script + compliance checks per month (-1 = unlimited) */
    val scriptsPerMonth: Double? = null,
    /** editor projects kept in the account (/v1/projects) */
    val maxProjects: Double? = null,
)

@Serializable
data class PlannerAssessment(
    val videoInsightSummary: String = "",
    val needs: List<PlannerAssessmentNeed> = emptyList(),
)

@Serializable
data class PlannerAssessmentNeed(
    val topic: String = "",
    val reason: String = "",
    val plannerQuestionGoal: String = "",
    val suggestedDefault: String = "",
)

@Serializable
data class PlannerCheck(
    val id: String = "",
    val text: String = "",
    val done: Boolean = false,
)

@Serializable
data class PlannerData(
    val items: List<PlannerItem> = emptyList(),
    val orders: List<PlannerOrder> = emptyList(),
    /** more orders than these: go on with GET /v1/hub/planner/orders?cursor= (Paged<PlannerOrder>) */
    val ordersPage: PageInfo? = null,
)

@Serializable
data class PlannerItem(
    val id: String = "",
    val kind: PlannerKind = "",
    val title: String = "",
    val status: PlannerStatus = "",
    /** YYYY-MM-DD: the day it is due to be posted (or, for income, the day the money counts) */
    val date: String? = null,
    /** HH:MM */
    val time: String? = null,
    val platforms: List<SocialPlatform> = emptyList(),
    /** brand or shop the work is for */
    val brand: String = "",
    val dealType: DealType? = null,
    /** baht: the agreed fee (job) or the amount (income) */
    val amount: Double = 0.0,
    val pay: PayStatus = "",
    val notes: String = "",
    val checklist: List<PlannerCheck> = emptyList(),
    val draftUrl: String? = null,
    val postUrl: String? = null,
    /** views after posting, typed in by the creator */
    val views: Double? = null,
    /** Deal CRM stage for brand jobs */
    val crmStage: CrmStage? = null,
    /** AI-generated script + hooks + compliance checks (used by Teleprompter & Studio) */
    val scriptData: ScriptData? = null,
    /** TikTok Shop affiliate GMV / sales generated, baht */
    val gmv: Double? = null,
    /** withholding tax the client takes off this payment, percent; missing = not set (counted as 0) */
    val whtPct: Double? = null,
    /** uploaded 50 ทวิ (ทวิ 50) tax document URL */
    val taxDocUrl: String? = null,
    /** Thai tax year (e.g. 2569 / 2026) */
    val taxYear: Double? = null,
    /** invoice / quotation reference number */
    val invoiceNo: String? = null,
    /** when the clip went live (used for 15d/30d overdue payment alerts) */
    val postedAt: String? = null,
    /** when the client's money came in */
    val paidAt: String? = null,
    val clientContact: String? = null,
    val clientTaxId: String? = null,
    val clientAddress: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class PlannerOrder(
    val id: String = "",
    val title: String = "",
    val brand: String = "",
    val status: OrderStatus = "",
    /** YYYY-MM-DD the work is due */
    val date: String = "",
    /** what the creator receives after Edity's fee */
    val net: Double = 0.0,
    /** money released to the creator */
    val paid: Boolean = false,
)

@Serializable
data class PlanOp(
    val tool: OpTool = "",
    val why: String = "",
    val timeRef: String = "",
    val assetId: String = "",
    val start: Double = 0.0,
    val end: Double = 0.0,
    val text: String? = null,
    val preset: String? = null,
    val position: String? = null,
    val x: Double? = null,
    val y: Double? = null,
    val rotation: Double? = null,
    val font: String? = null,
    val size: Double? = null,
    val color: String? = null,
    val background: String? = null,
    val highlights: List<String>? = null,
    val animationIn: String? = null,
    val animationOut: String? = null,
    val captionLines: List<TimedText>? = null,
    val maxCharsPerLine: Double? = null,
    val soundId: String? = null,
    val volume: Double? = null,
    val duck: Boolean? = null,
    val scale: Double? = null,
    val focusX: Double? = null,
    val focusY: Double? = null,
    val emoji: String? = null,
    val effect: String? = null,
    val intensity: Double? = null,
    /** text / sticker / image: movement that keeps going while it is on screen */
    val motion: String? = null,
    /** text: a thin line under the last line */
    val underline: Boolean? = null,
    /** text: bend a single line along an arc, degrees (+ arches up) */
    val arc: Double? = null,
    /** short English search terms for a free-to-use photo, e.g. "raspberry fruit isolated" */
    val imageQuery: String? = null,
    /** English description to draw when AI pictures are allowed */
    val imagePrompt: String? = null,
    val imageSubject: String? = null,
    val imageLook: String? = null,
    val frame: String? = null,
    /** filled by the client after it found or made the picture (not by the model) */
    val imageAssetId: String? = null,
    /** id from userPictures: place that picture (no imageQuery / imagePrompt needed) */
    val pictureId: String? = null,
    /** how it sits in the frame (PICTURE_LAYOUTS) */
    val layout: String? = null,
    /** id from userOverlays: place that video clip on an overlay track */
    val overlayId: String? = null,
    /** pip = in-frame layer, cutaway = full-screen B-roll over speaker voice, split = upper split screen */
    val overlayMode: OverlayLayout? = null,
    /** source in-point inside the overlay video clip (seconds) */
    val clipFrom: Double? = null,
    /** source out-point inside the overlay video clip (seconds) */
    val clipTo: Double? = null,
    /** mute the overlay clip audio so the main speaker's voice stays clear (default true) */
    val muteOverlay: Boolean? = null,
)

@Serializable
data class PlanSegment(
    val assetId: String = "",
    val from: Double = 0.0,
    val to: Double = 0.0,
    val speed: Double = 0.0,
    val transition: String = "",
    val why: String = "",
)

@Serializable
data class PlanState(
    val plan: PlanId = "",
    val until: String? = null,
    val plans: Map<String, PlanInfo> = emptyMap(),
    /** `usedBytes` is everything that counts: the video library, and `projectBytes` of files kept with projects */
    val storage: PlanStateStorage = PlanStateStorage(),
    /** when the next monthly credits arrive (paid plans) */
    val nextCreditsAt: String? = null,
    /** this server lets an account switch plans without paying (test mode); otherwise use PromptPay checkout */
    val selfServe: Boolean = false,
    /** active Pro-mode AI discount percentage (10%) */
    val proDiscountPct: Double? = null,
    /** live marketplace fee savings math based on recent orders */
    val feeMath: PlanStateFeeMath? = null,
)

@Serializable
data class PlanStateFeeMath(
    val monthlyOrderVolume: Double = 0.0,
    val proSavingsThb: Double = 0.0,
    val creatorFeePct: Double = 0.0,
    val proFeePct: Double = 0.0,
)

@Serializable
data class PlanStateStorage(
    val usedBytes: Double = 0.0,
    val limitBytes: Double = 0.0,
    val videos: Double = 0.0,
    val maxVideos: Double? = null,
    val projectBytes: Double? = null,
    val projects: Double? = null,
    val maxProjects: Double? = null,
)

@Serializable
data class PlatformStat(
    val platform: SocialPlatform = "",
    val followers: Double = 0.0,
    val avgViews: Double = 0.0,
    /** link to the channel, so an employer can check it */
    val url: String? = null,
)

@Serializable
data class PortfolioItem(
    /** absent on older rows */
    val id: String? = null,
    val title: String = "",
    val platform: SocialPlatform = "",
    val views: Double = 0.0,
    /** image URL; empty when the item only has a link */
    val thumb: String = "",
    /** link to the post */
    val url: String? = null,
    /** a clip from the creator's video library (Pro) */
    val videoUrl: String? = null,
    /** who it was made for, when it was paid work */
    val brand: String? = null,
)

@Serializable
data class PricingRates(
    val creditsPerUsd: Double = 0.0,
    val tierMultipliers: PricingRatesTierMultipliers = PricingRatesTierMultipliers(),
    /** Pro-plan discount on Pro-mode work, percent */
    val proDiscountPct: Double = 0.0,
)

@Serializable
data class PricingRatesTierMultipliers(
    val balanced: Double = 0.0,
    val pro: Double = 0.0,
)

@Serializable
data class Project(
    val id: String = "",
    val name: String = "",
    val aspectRatio: AspectRatio = "",
    val fps: Double = 0.0,
    val background: String = "",
    /** Tracks in display order: index 0 is the TOP track (drawn last / on top). */
    val tracks: List<TimelineTrack> = emptyList(),
    val clips: List<Clip> = emptyList(),
    val assets: List<MediaAsset> = emptyList(),
    /** named points on the ruler (optional: older saved projects have none) */
    val markers: List<Marker>? = null,
    /** the template this project was started from: an export of it counts for the template's maker */
    val templateId: String? = null,
)

@Serializable
data class ProjectFile(
    val assetId: String = "",
    val name: String = "",
    val contentType: String = "",
    val bytes: Double = 0.0,
    /** opens for 12 to 24 hours, reads by Range */
    val url: String = "",
)

@Serializable
data class PropKey(
    val t: Double = 0.0,
    val v: Double = 0.0,
    val ease: KeyEase? = null,
    /** only with `ease: "custom"` */
    val curve: List<Double>? = null,
)

@Serializable
data class Proposal(
    val id: String = "",
    val jobId: String = "",
    val creatorId: String = "",
    val creator: ProposalCreator? = null,
    /** may be empty: the creator's profile goes along with every offer */
    val message: String = "",
    val price: Double = 0.0,
    val days: Double = 0.0,
    val status: String = "",
    val createdAt: String = "",
)

@Serializable
data class ProposalCreator(
    val id: String = "",
    val handle: String = "",
    val name: String = "",
    val avatar: String? = null,
    /** one line under the name, e.g. "รีวิวสกินแคร์ผิวแพ้ง่าย พูดตรง" */
    val tagline: String = "",
    val platforms: List<PlatformStat> = emptyList(),
    val rating: Double = 0.0,
    val reviewCount: Double = 0.0,
    val completedOrders: Double = 0.0,
    val verified: Boolean = false,
    val level: CreatorLevel = "",
)

@Serializable
data class PublicMediaKit(
    val creator: PublicMediaKitCreator = PublicMediaKitCreator(),
    val services: List<ServiceCard> = emptyList(),
    /** average views, and what it was worked out from; 0 = not shown */
    val avgViewsComputed: Double = 0.0,
    val avgViewsFrom: String = "",
    val postsCounted: Double = 0.0,
    val totalFollowers: Double = 0.0,
    val topClips: List<PortfolioItem> = emptyList(),
    val hideBranding: Boolean = false,
)

@Serializable
data class PublicMediaKitCreator(
    val id: String = "",
    val handle: String = "",
    val name: String = "",
    val avatar: String? = null,
    /** one line under the name, e.g. "รีวิวสกินแคร์ผิวแพ้ง่าย พูดตรง" */
    val tagline: String = "",
    val bio: String = "",
    val city: String = "",
    val categories: List<MarketCategory> = emptyList(),
    val platforms: List<PlatformStat> = emptyList(),
    val rating: Double = 0.0,
    val reviewCount: Double = 0.0,
    val completedOrders: Double = 0.0,
    /** median hours to first reply */
    val responseHours: Double = 0.0,
    val verified: Boolean = false,
    val level: CreatorLevel = "",
    val styles: List<ContentStyle> = emptyList(),
    val dealTypes: List<DealType> = emptyList(),
    /** lowest price for one clip, baht; 0 = not stated */
    val rateFrom: Double = 0.0,
    /** open: taking work · limited: a few slots · closed: not now */
    val availability: String = "",
    /** seed data shown before real creators sign up */
    val demo: Boolean = false,
    /** up to three portfolio thumbnails */
    val samples: List<String> = emptyList(),
    /** 0-100 from finished orders on Edity; missing until there are enough of them (SCORE_MIN_ORDERS) */
    val score: Double? = null,
    /** the creator paid to be shown first; always labelled */
    val boosted: Boolean? = null,
    val serviceCount: Double = 0.0,
    /** the signed-in employer saved this creator */
    val saved: Boolean? = null,
    val portfolio: List<PortfolioItem> = emptyList(),
    /** customizable Live Media Kit settings */
    val mediaKit: MediaKitConfig? = null,
    val onTimePct: Double = 0.0,
)

@Serializable
data class ReferralSummary(
    val code: String = "",
    val link: String = "",
    val bonusCredits: Double = 0.0,
    val maxReferrals: Double = 0.0,
    val rewardedCount: Double = 0.0,
    val pendingCount: Double = 0.0,
    val totalCreditsEarned: Double = 0.0,
)

@Serializable
data class ReportAnswer(
    val ok: Boolean = false,
    /** the person behind it is blocked now; false when that was not asked for, or there is no account to block (sample profiles) */
    val blocked: Boolean = false,
)

@Serializable
data class ReportRequest(
    val target: ReportTarget = "",
    /** user: the id of a creator profile or an account (Order.creatorId, Order.buyerId, JobPost.ownerId). message: OrderMessage.id */
    val id: String = "",
    /** with target "message" */
    val orderId: String? = null,
    val reason: ReportReason = "",
    val note: String? = null,
    /** also block the person behind it */
    val block: Boolean? = null,
)

@Serializable
data class ReviewComment(
    val id: String = "",
    val reviewId: String = "",
    val timeSec: Double = 0.0,
    val authorName: String = "",
    /** only the owner of the link sees it */
    val authorEmail: String? = null,
    val authorRole: String = "",
    /** which version of the draft it was written on */
    val round: Double = 0.0,
    val tag: String = "",
    val text: String = "",
    val resolved: Boolean = false,
    val createdAt: String = "",
)

@Serializable
data class ReviewLink(
    val id: String = "",
    val token: String = "",
    val videoId: String? = null,
    val title: String = "",
    val accessMode: ReviewAccessMode = "",
    val allowedEmails: List<String> = emptyList(),
    val expiresAt: String? = null,
    /** the order this draft was sent for */
    val orderId: String? = null,
    /** 1 for the first draft, +1 each time a new version replaces it */
    val round: Double = 0.0,
    val approvedAt: String? = null,
    val approvedBy: String? = null,
    val changesRequestedAt: String? = null,
    /** viewers may download the clean file */
    val released: Boolean = false,
    /** viewers get a copy with the watermark burned in, never the real file */
    val watermarked: Boolean = false,
    val hideBranding: Boolean = false,
    val createdAt: String = "",
    val commentCount: Double? = null,
    val openCount: Double? = null,
)

@Serializable
data class ReviewRoomData(
    val locked: String? = null,
    val ownerName: String = "",
    val ownerHandle: String? = null,
    val review: ReviewLink? = null,
    val comments: List<ReviewComment> = emptyList(),
    /** owner: made the link · buyer: hired them for the linked order · guest: anyone else */
    val role: String = "",
    /** what the player loads: the watermarked copy for viewers, the real clip for the owner */
    val streamUrl: String? = null,
    /** the clean file; only for the owner, or once it is released */
    val downloadUrl: String? = null,
    val order: ReviewRoomDataOrder? = null,
)

@Serializable
data class ReviewRoomDataOrder(
    val id: String = "",
    val title: String = "",
    val status: OrderStatus = "",
    val revisionsLeft: Double = 0.0,
)

@Serializable
data class RevisePatch(
    val op: String = "",
    val why: String = "",
    /** What the model sends for update/global: one entry per changed field, values as text. (A flat object with ~30 optional keys made the model fill defaults everywhere, and with schema-ordered decoding it could not go back to `x`/`y` after writing `size`.) `normalizePatch` turns this into the flat fields below. */
    val set: List<RevisePatchSet>? = null,
    /** filled by normalizePatch: the only fields an update/global may change */
    val fields: List<PatchField>? = null,
    /** update/delete: explicit clip ids from the timeline */
    val clipIds: List<String>? = null,
    /** update/delete: every clip of this kind (e.g. all captions) */
    val targetRole: ReviseTargetRole? = null,
    val text: String? = null,
    val start: Double? = null,
    val end: Double? = null,
    val x: Double? = null,
    val y: Double? = null,
    val scale: Double? = null,
    val rotation: Double? = null,
    val opacity: Double? = null,
    val size: Double? = null,
    val sizeMul: Double? = null,
    val color: String? = null,
    val font: String? = null,
    val weight: Double? = null,
    val background: String? = null,
    val strokeColor: String? = null,
    val strokeWidth: Double? = null,
    val highlightColor: String? = null,
    val highlights: List<String>? = null,
    val preset: String? = null,
    val animationIn: String? = null,
    val animationOut: String? = null,
    val volume: Double? = null,
    val volumeMul: Double? = null,
    val muted: Boolean? = null,
    val speed: Double? = null,
    val emoji: String? = null,
    val effect: String? = null,
    val intensity: Double? = null,
    val motion: String? = null,
    val underline: Boolean? = null,
    val arc: Double? = null,
    val frame: String? = null,
    val add: PlanOp? = null,
    val aspectRatio: AspectRatio? = null,
    val filterPreset: String? = null,
)

@Serializable
data class RevisePatchSet(
    val field: PatchField = "",
    val value: String = "",
)

@Serializable
data class ReviseResult(
    val action: String = "",
    val reply: String = "",
    val patches: List<RevisePatch> = emptyList(),
)

@Serializable
data class SavedProject(
    val project: CloudProject = CloudProject(),
    /** asset ids whose files are not kept here yet; empty when `keepFiles` is off */
    val missing: List<String> = emptyList(),
)

@Serializable
data class SavedVideo(
    val video: CreatorVideo = CreatorVideo(),
    /** Legacy servers may keep a video only. New servers reject snapshots over 3,500,000 UTF-8 bytes with 413. */
    val projectSaved: Boolean? = null,
)

@Serializable
data class SaveProjectRequest(
    /** 0 for one that was never saved here, otherwise the version this device had */
    val baseVersion: Double = 0.0,
    val data: Project = Project(),
    val device: String = "",
    val thumb: String? = null,
    val keepFiles: Boolean? = null,
    /** made new for every save: sending the same save again changes nothing */
    val saveId: String = "",
)

@Serializable
data class ScriptComplianceFlag(
    val phrase: String = "",
    val risk: String = "",
    val reason: String = "",
    val safeAlternative: String = "",
)

@Serializable
data class ScriptData(
    val product: String = "",
    val goal: String = "",
    val hooks: List<ScriptHook> = emptyList(),
    val lines: List<ScriptLine> = emptyList(),
    val directorTips: List<String> = emptyList(),
    val compliance: List<ScriptComplianceFlag> = emptyList(),
    val safeScore: Double = 0.0,
    val generatedAt: String = "",
)

@Serializable
data class ScriptHook(
    val label: String = "",
    val angle: String = "",
    val text: String = "",
    val visualTip: String = "",
)

@Serializable
data class ScriptLine(
    val timeRange: String = "",
    val section: String = "",
    val spoken: String = "",
    val visual: String = "",
    val onScreenText: String? = null,
)

@Serializable
data class ServiceCard(
    val creator: ServiceCardCreator = ServiceCardCreator(),
    val startingPrice: Double = 0.0,
    /** the creator paid to be shown first; always labelled */
    val boosted: Boolean? = null,
    val id: String = "",
    val creatorId: String = "",
    val title: String = "",
    val category: MarketCategory = "",
    val platforms: List<SocialPlatform> = emptyList(),
    val cover: String = "",
    val description: String = "",
    val packages: List<ServicePackage> = emptyList(),
    val faq: List<ServiceCardFaq> = emptyList(),
    val rating: Double = 0.0,
    val reviewCount: Double = 0.0,
    val orders: Double = 0.0,
    val createdAt: String = "",
    /** draft: only its owner sees it · paused: hidden for now · published: listed */
    val status: String = "",
    /** the Edity team took it down, whatever `status` says: only its owner still gets it (REMOVED_NOTES) */
    val removedAt: String? = null,
)

@Serializable
data class ServiceCardCreator(
    val id: String = "",
    val handle: String = "",
    val name: String = "",
    val avatar: String? = null,
    val platforms: List<PlatformStat> = emptyList(),
    /** median hours to first reply */
    val responseHours: Double = 0.0,
    val verified: Boolean = false,
    val level: CreatorLevel = "",
    /** seed data shown before real creators sign up */
    val demo: Boolean = false,
)

@Serializable
data class ServiceCardFaq(
    val q: String = "",
    val a: String = "",
)

@Serializable
data class ServicePackage(
    val tier: PackageTier = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val days: Double = 0.0,
    val revisions: Double = 0.0,
    val deliverables: List<String> = emptyList(),
    /** how long the brand may reuse the clip in ads, e.g. "30 วัน" or "ไม่รวม" */
    val usageRights: String = "",
)

@Serializable
data class SmartBriefDraft(
    val title: String = "",
    val body: String = "",
    val deliverables: List<String> = emptyList(),
    val recommendedBudgetMin: Double = 0.0,
    val recommendedBudgetMax: Double = 0.0,
    val complianceWarnings: List<String> = emptyList(),
    val hookSuggestions: List<String> = emptyList(),
    val agreementText: String = "",
)

@Serializable
data class Sound(
    val id: String = "",
    val kind: SoundKind = "",
    /** the name its author gave it */
    val title: String = "",
    /** what the editor shows */
    val label: String = "",
    val category: String = "",
    val tags: List<String> = emptyList(),
    /** seconds */
    val duration: Double = 0.0,
    val url: String = "",
    val licence: String = "",
    val author: String = "",
    val sourceName: String = "",
    val sourceUrl: String = "",
)

@Serializable
data class SpokenLine(
    val from: Double = 0.0,
    val to: Double = 0.0,
    val text: String = "",
)

@Serializable
data class StyleDNA(
    /** every on-screen text / picture the reader saw, in time order (optional on styles saved before this existed) */
    val observations: List<StyleObservation>? = null,
    val textRoles: List<TextRoleStyle>? = null,
    val illustrations: StyleIllustrations? = null,
    /** what the creator will read back, plain Thai, no emoji */
    val summary: String = "",
    val tone: String = "",
    val contentFormat: String = "",
    val stylePreset: StylePreset = "",
    val aspectRatio: AspectRatio = "",
    val pacing: StyleDNAPacing = StyleDNAPacing(),
    val captions: StyleDNACaptions = StyleDNACaptions(),
    val text: StyleDNAText = StyleDNAText(),
    val overlays: StyleDNAOverlays = StyleDNAOverlays(),
    val audio: StyleDNAAudio = StyleDNAAudio(),
    val visual: StyleDNAVisual = StyleDNAVisual(),
    val hook: String = "",
    val cta: String = "",
    val structure: List<String> = emptyList(),
    val avoid: List<String> = emptyList(),
    val plannerDirectives: List<String> = emptyList(),
    /** 0..1 — how sure the model is; low when the reference is short or unedited */
    val confidence: Double = 0.0,
)

@Serializable
data class StyleDNAAudio(
    val musicMode: String = "",
    val musicMood: String = "",
    val sfxIntensityPct: Double = 0.0,
    val sfxTypes: List<String> = emptyList(),
    val voiceFirst: Boolean = false,
)

@Serializable
data class StyleDNACaptions(
    val mode: String = "",
    val position: String = "",
    val maxWordsPerLine: Double = 0.0,
    val emphasisStyle: String = "",
)

@Serializable
data class StyleDNAOverlays(
    val productHeaders: Boolean = false,
    val keywordPops: Boolean = false,
    val badges: Boolean = false,
    val priceTags: Boolean = false,
    val stickers: Boolean = false,
)

@Serializable
data class StyleDNAPacing(
    val avgShotSeconds: Double = 0.0,
    val cutStyle: String = "",
    val keepsPauses: Boolean = false,
)

@Serializable
data class StyleDNAText(
    val font: String = "",
    val primaryColor: String = "",
    val highlightColor: String = "",
    val strokeColor: String = "",
    val backgroundBox: Boolean = false,
    val animationIn: String = "",
    val headerStyle: String = "",
    val emojiUse: String = "",
)

@Serializable
data class StyleDNAVisual(
    val zoomPunchIns: String = "",
    val transitions: List<String> = emptyList(),
    val filterPreset: String = "",
    val colorLook: String = "",
)

@Serializable
data class StyleIllustrations(
    val used: Boolean = false,
    val look: ImageLook = "",
    val frame: ImageFrame = "",
    val subjects: List<String> = emptyList(),
    val placement: String = "",
    /** when pictures show up, e.g. "every time a scent note is named" */
    val trigger: String = "",
    val perMinute: Double = 0.0,
    val animationIn: String = "",
    val motion: String = "",
    val holdSeconds: Double = 0.0,
)

@Serializable
data class StyleObservation(
    val at: Double = 0.0,
    val kind: String = "",
    val content: String = "",
    val role: String = "",
    val position: String = "",
    val entrance: String = "",
    val idle: String = "",
    val rotation: Double = 0.0,
    val curved: Boolean = false,
    val underline: Boolean = false,
    val look: String = "",
)

@Serializable
data class StylePack(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    /** 0 = free, else STYLE_PACK_PRICE */
    val price: Double = 0.0,
    /** only for people who have the pack */
    val dna: StyleDNA? = null,
    /** one line about the style, for the feed */
    val summary: String? = null,
    val sampleBefore: String? = null,
    val sampleAfter: String? = null,
    val sales: Double = 0.0,
    val status: String = "",
    val createdAt: String = "",
    val owned: Boolean? = null,
    /** the Edity team took it down: its author and whoever has it already still get it */
    val removedAt: String? = null,
)

@Serializable
data class StyleProfile(
    val id: String = "",
    val name: String = "",
    /** file name of the reference clip it came from */
    val sourceName: String = "",
    val dna: StyleDNA = StyleDNA(),
    val isDefault: Boolean = false,
    /** set when unlocked via AI Style Pack marketplace (exempt from Free 1-style limit) */
    val packId: String? = null,
    val createdAt: String = "",
)

@Serializable
data class TemplateAuthor(
    val id: String = "",
    val name: String = "",
    val handle: String = "",
)

@Serializable
data class TemplateSfx(
    val slot: Double = 0.0,
    val offset: Double = 0.0,
    val id: String = "",
)

@Serializable
data class TemplateSlot(
    /** what to film for this slot, shown on the placeholder */
    val label: String = "",
    val hint: String = "",
    val duration: Double = 0.0,
    val transition: String = "",
    val motion: SlotMotion = "",
)

@Serializable
data class TemplateSpec(
    val title: String = "",
    val description: String = "",
    val category: TemplateCategory = "",
    val tags: List<String> = emptyList(),
    val aspectRatio: AspectRatio = "",
    val mood: String = "",
    val music: String = "",
    val filterPreset: String = "",
    val slots: List<TemplateSlot> = emptyList(),
    val texts: List<TemplateText> = emptyList(),
    val sfx: List<TemplateSfx> = emptyList(),
    val stickers: List<TemplateSticker> = emptyList(),
)

@Serializable
data class TemplateSticker(
    val slot: Double = 0.0,
    val offset: Double = 0.0,
    val duration: Double = 0.0,
    val emoji: String = "",
    val corner: StickerCorner = "",
)

@Serializable
data class TemplateText(
    val slot: Double = 0.0,
    val offset: Double = 0.0,
    val duration: Double = 0.0,
    val text: String = "",
    val preset: String = "",
    val position: TextPosition = "",
    val animationIn: String = "",
    val highlights: List<String> = emptyList(),
)

@Serializable
data class TextRoleStyle(
    val role: TextRole = "",
    /** closest editor preset */
    val preset: String = "",
    val font: String = "",
    val color: String = "",
    val highlightColor: String = "",
    val strokeColor: String = "",
    /** "none" or #RRGGBB */
    val background: String = "",
    val size: String = "",
    val position: String = "",
    /** typical tilt in degrees (absolute) */
    val rotation: Double = 0.0,
    /** tilt changes from one appearance to the next (left / right) */
    val rotationVaries: Boolean = false,
    val animationIn: String = "",
    val animationOut: String = "",
    val motion: String = "",
    val underline: Boolean = false,
    val arc: Double = 0.0,
    val letterSpacing: String = "",
    val example: String = "",
)

@Serializable
data class TextStyle(
    val font: String = "",
    val size: Double = 0.0,
    val weight: Double = 0.0,
    val color: String = "",
    val strokeColor: String = "",
    val strokeWidth: Double = 0.0,
    val background: String? = null,
    val backgroundPadding: Double = 0.0,
    val backgroundRadius: Double = 0.0,
    val shadow: Boolean = false,
    val align: String = "",
    val lineHeight: Double = 0.0,
    val maxWidth: Double = 0.0,
    val highlightColor: String = "",
    val italic: Boolean = false,
    val letterSpacing: Double = 0.0,
    /** optional scale multiplier for line 1 (e.g. 0.68 for Brand\n*Category*\nModel product header cards) */
    val secondLineScale: Double? = null,
    /** optional scale multiplier for line 2+ (e.g. 0.54 for 3-tier Thai KOL product cards: Brand / Category / Shade) */
    val thirdLineScale: Double? = null,
    /** a line under the last line, drawn in as the text arrives */
    val underline: Boolean? = null,
    /** bend single-line text along an arc: degrees of arc, + arches up, - dips down (0 = straight) */
    val arc: Double? = null,
)

@Serializable
data class TierTypicalCredits(
    val clip: Double = 0.0,
    val clipWithReference: Double = 0.0,
    val revise: Double = 0.0,
    val template: Double = 0.0,
)

@Serializable
data class TierTypicalUsd(
    val clip: Double = 0.0,
    val clipWithReference: Double = 0.0,
    val revise: Double = 0.0,
    val template: Double = 0.0,
)

@Serializable
data class TimedText(
    val start: Double = 0.0,
    val end: Double = 0.0,
    val text: String = "",
)

@Serializable
data class TimelineTrack(
    val id: String = "",
    val kind: TrackKind = "",
    val name: String = "",
    val muted: Boolean = false,
    val hidden: Boolean = false,
    val locked: Boolean = false,
)

@Serializable
data class TimeSpan(
    val start: Double = 0.0,
    val end: Double = 0.0,
)

@Serializable
data class UgcPackDef(
    val id: UgcPackId = "",
    val name: String = "",
    val clips: Double = 0.0,
    val priceThb: Double = 0.0,
    val perClipThb: Double = 0.0,
    /** what the creator is offered per clip */
    val creatorThb: Double = 0.0,
    val adDays: Double = 0.0,
    val editableHandoff: Boolean = false,
    val includes: List<String> = emptyList(),
)

@Serializable
data class UgcPackOrder(
    val id: String = "",
    val employerUserId: String = "",
    val packId: UgcPackId = "",
    val clipsTotal: Double = 0.0,
    val clipsUsed: Double = 0.0,
    val priceThb: Double = 0.0,
    val status: String = "",
    val campaignId: String? = null,
    val createdAt: String = "",
)

@Serializable
data class UploadFinish(
    val url: String = "",
    val left: List<UploadPart> = emptyList(),
)

@Serializable
data class UploadPart(
    val n: Double = 0.0,
    val url: String = "",
)

@Serializable
data class UploadParts(
    /** names this upload to POST /v1/uploads/finish, for a day */
    val ticket: String = "",
    /** bytes in every part but the last */
    val partSize: Double = 0.0,
    val left: List<UploadPart> = emptyList(),
)

@Serializable
data class UploadPut(
    val url: String = "",
    val headers: Map<String, String> = emptyMap(),
)

@Serializable
data class UploadStatus(
    val ready: Boolean = false,
    val maxBytes: Double = 0.0,
)

@Serializable
data class UploadTarget(
    /** the file's address once it is there: this goes into the profile, the order, the project */
    val url: String = "",
    /** one request for the whole file, sent as it is with the file as the body */
    val put: UploadPut? = null,
    /** a larger file: PUT each part of it to its own link, then ask POST /v1/uploads/finish */
    val parts: UploadParts? = null,
)

@Serializable
data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val role: Role = "",
    /** creator profile id when role = creator */
    val creatorId: String? = null,
    val createdAt: String = "",
    /** a sample account from the seed data */
    val demo: Boolean = false,
    val emailVerified: Boolean = false,
    /** profile picture (from Google, or uploaded) */
    val image: String? = null,
    val status: UserStatus = "",
    /** whole credits left for AI work; can be a little below 0 right after a run that used the last of them */
    val credits: Double = 0.0,
    /** Creator Hub plan in effect now (a paid plan past its end date reads as "free") */
    val plan: PlanId = "",
    /** when the paid period ends */
    val planUntil: String? = null,
    /** may open the admin console (/admin). Set by hand in the database (users.is_admin) */
    val isAdmin: Boolean? = null,
    /** unique Gamma-style referral code */
    val referralCode: String? = null,
)

@Serializable
data class UserOverlay(
    val id: String = "",
    val name: String = "",
    val duration: Double = 0.0,
    val width: Double = 0.0,
    val height: Double = 0.0,
    /** one line a creator can read: what this clip shows (< 60 chars, no emoji) */
    val description: String = "",
    /** concrete action/scenes visible in the clip (1-2 sentences) */
    val shows: String = "",
    /** best highlight start inside the overlay clip (seconds) */
    val bestStart: Double = 0.0,
    /** best highlight end inside the overlay clip (seconds) */
    val bestEnd: Double = 0.0,
    val orientation: String = "",
    val suggestedPlacement: OverlayLayout = "",
    /** short Thai cue of when it could fit */
    val suggestedMoment: String = "",
    /** optional placement/usage instruction typed by the user on upload (highest priority!) */
    val userPrompt: String? = null,
)

@Serializable
data class UserPicture(
    val id: String = "",
    val name: String = "",
    val width: Double = 0.0,
    val height: Double = 0.0,
    /** one line a creator can read: what this picture is */
    val description: String = "",
    /** what is in it, concretely */
    val shows: String = "",
    /** words readable in the picture, "" when there are none */
    val text: String = "",
    val kind: PictureKind = "",
    /** from the pixel size, not from the model */
    val orientation: String = "",
    /** still clear at a fifth of the screen width (one plain subject, no small print) */
    val readsSmall: Boolean = false,
    /** where the subject is inside the picture, 0-100 from the left / from the top (crops keep it in view) */
    val focusX: Double = 0.0,
    val focusY: Double = 0.0,
    /** optional placement/usage instruction typed by the user on upload (highest priority!) */
    val userPrompt: String? = null,
)

@Serializable
data class UserPreferences(
    val summaryForUser: String = "",
    val summaryForPlanner: String = "",
    val captionMode: String = "",
    /** Thai KOL visual text archetype chosen by user */
    val textArchetype: String? = null,
    /** text animation energy: minimal-clean, balanced-kol, or lively-kinetic */
    val textEnergy: String? = null,
    val sfxIntensityPct: Double = 0.0,
    val sfxStyle: String = "",
    val textSfxSync: String = "",
    val musicMode: String = "",
    /** 0 = ปล่อยไหลธรรมชาติไม่ตัดเงียบ, 25 = ตัดเฉพาะเดดแอร์ยาว, 55 = กระชับกำลังดี, 85-100 = กระชับไวมาก (ห้ามตัดกลางประโยค) */
    val pacingTightnessPct: Double? = null,
    val pacingStyle: String = "",
    val keepFunnyMoments: Boolean = false,
    val directives: List<String> = emptyList(),
    /** illustrations: only when the user said yes (questions step) or the reference clip uses them */
    val illustrations: IllustrationPrefs? = null,
)

@Serializable
data class WaitingCounts(
    /** orders to work on as a creator */
    val hub: Double = 0.0,
    /** as an employer: the two below together */
    val employer: Double = 0.0,
    /** orders to pay, or a draft or post to check */
    val employerOrders: Double = 0.0,
    /** offers on open jobs with no answer yet */
    val employerOffers: Double = 0.0,
    /** open invites from employers */
    val invites: Double = 0.0,
    /** new messages from the media kit */
    val inquiries: Double = 0.0,
    /** what the Edity team told them and they have not read: GET /v1/me/notices */
    val notices: Double = 0.0,
)

@Serializable
data class ZoomKey(
    val t: Double = 0.0,
    val scale: Double = 0.0,
    val x: Double = 0.0,
    val y: Double = 0.0,
)

