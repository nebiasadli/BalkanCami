# -*- coding: utf-8 -*-
"""Turkish (default), English, Bulgarian, French, Dutch, Arabic strings - part 5 (V6.0)."""

STRINGS = [
    # --- Notification channels: mosque / Facebook ---
    ("channel_mosque_posts_name", "Cami bildirimi · paylaşımlar", "Mosque notifications · posts", "Известия от джамията · публикации", "Notifications de la mosquée · publications", "Moskeemeldingen · berichten", "إشعارات المسجد · المنشورات"),
    ("channel_mosque_posts_description", "Balkan Cami Facebook sayfasındaki yeni paylaşımlar.", "New posts from the Balkan Cami Facebook page.", "Нови публикации от страницата на Balkan Cami във Facebook.", "Nouvelles publications de la page Facebook Balkan Cami.", "Nieuwe berichten van de Balkan Cami Facebookpagina.", "منشورات جديدة من صفحة Balkan Cami على فيسبوك."),
    ("channel_mosque_posts_silent_name", "Cami bildirimi · paylaşımlar (sessiz)", "Mosque notifications · posts (silent)", "Известия от джамията · публикации (без звук)", "Notifications de la mosquée · publications (silencieux)", "Moskeemeldingen · berichten (stil)", "إشعارات المسجد · المنشورات (صامت)"),
    ("channel_mosque_posts_silent_description", "Yeni paylaşımlar yalnızca görsel olarak gösterilir.", "New posts are shown visually only.", "Новите публикации се показват само визуално.", "Les nouvelles publications s’affichent sans son.", "Nieuwe berichten worden alleen visueel getoond.", "تُعرض المنشورات الجديدة بصريًا فقط."),
    ("channel_mosque_live_name", "Cami bildirimi · canlı yayın", "Mosque notifications · live", "Известия от джамията · на живо", "Notifications de la mosquée · direct", "Moskeemeldingen · live", "إشعارات المسجد · البث المباشر"),
    ("channel_mosque_live_description", "Balkan Cami canlı yayına başladığında bildirir.", "Alerts when Balkan Cami starts a live stream.", "Известява, когато Balkan Cami започне предаване на живо.", "Prévient quand Balkan Cami commence un direct.", "Meldt wanneer Balkan Cami live gaat.", "ينبّه عند بدء Balkan Cami بثًا مباشرًا."),
    ("channel_mosque_live_silent_name", "Cami bildirimi · canlı yayın (sessiz)", "Mosque notifications · live (silent)", "Известия от джамията · на живо (без звук)", "Notifications de la mosquée · direct (silencieux)", "Moskeemeldingen · live (stil)", "إشعارات المسجد · البث المباشر (صامت)"),
    ("channel_mosque_live_silent_description", "Canlı yayın bildirimi yalnızca görsel olarak gösterilir.", "Live stream alerts are shown visually only.", "Известията за живо предаване се показват само визуално.", "Les alertes de direct s’affichent sans son.", "Livemeldingen worden alleen visueel getoond.", "تُعرض تنبيهات البث المباشر بصريًا فقط."),

    # --- Facebook content labels ---
    ("mosque_live_title", "Balkan Cami canlı yayında!", "Balkan Cami is live!", "Balkan Cami излъчва на живо!", "Balkan Cami est en direct !", "Balkan Cami is live!", "بلقان جامع يبث مباشرة!"),
    ("mosque_live_body", "Canlı yayını izlemek için dokunun.", "Tap to watch the live stream.", "Докоснете, за да гледате на живо.", "Touchez pour regarder le direct.", "Tik om de livestream te bekijken.", "اضغط لمشاهدة البث المباشر."),
    ("mosque_post_title", "Balkan Cami — Yeni paylaşım", "Balkan Cami — New post", "Balkan Cami — Нова публикация", "Balkan Cami — Nouvelle publication", "Balkan Cami — Nieuw bericht", "بلقان جامع — منشور جديد"),
    ("mosque_post_body", "Balkan Cami yeni bir paylaşım yayınladı.", "Balkan Cami published a new post.", "Balkan Cami публикува нова публикация.", "Balkan Cami a publié une nouvelle publication.", "Balkan Cami heeft een nieuw bericht geplaatst.", "نشر بلقان جامع منشورًا جديدًا."),
    ("mosque_live_badge", "CANLI", "LIVE", "НА ЖИВО", "EN DIRECT", "LIVE", "مباشر"),

    # --- Central notification screen sections ---
    ("notifications_section_prayer", "Namaz bildirimleri", "Prayer notifications", "Известия за молитви", "Notifications de prière", "Gebedsmeldingen", "إشعارات الصلاة"),
    ("notifications_section_mosque", "Cami bildirimleri", "Mosque notifications", "Известия от джамията", "Notifications de la mosquée", "Moskeemeldingen", "إشعارات المسجد"),
    ("notifications_section_controls", "Bildirim kontrolü", "Notification control", "Контрол на известията", "Contrôle des notifications", "Meldingscontrole", "التحكم في الإشعارات"),
    ("notifications_mosque_title", "Facebook bildirimleri", "Facebook notifications", "Известия от Facebook", "Notifications Facebook", "Facebook-meldingen", "إشعارات فيسبوك"),
    ("notifications_mosque_body", "Balkan Cami sayfasındaki paylaşımlar ve canlı yayınlar", "Posts and live streams from the Balkan Cami page", "Публикации и предавания на живо от страницата на Balkan Cami", "Publications et directs de la page Balkan Cami", "Berichten en livestreams van de Balkan Cami-pagina", "منشورات وبثوث مباشرة من صفحة Balkan Cami"),
    ("notifications_mosque_posts", "Facebook paylaşımları", "Facebook posts", "Публикации във Facebook", "Publications Facebook", "Facebook-berichten", "منشورات فيسبوك"),
    ("notifications_mosque_posts_body", "Yeni metin, fotoğraf, video ve bağlantı paylaşımları", "New text, photo, video and link posts", "Нови текстове, снимки, видеа и връзки", "Nouvelles publications texte, photo, vidéo et lien", "Nieuwe tekst-, foto-, video- en linkberichten", "منشورات نصية وصور وفيديو وروابط جديدة"),
    ("notifications_mosque_live", "Facebook canlı yayınları", "Facebook live streams", "Предавания на живо във Facebook", "Directs Facebook", "Facebook-livestreams", "بثوث فيسبوك المباشرة"),
    ("notifications_mosque_live_body", "Yayın başladığında anında bildir", "Alert as soon as a stream starts", "Известява веднага щом започне предаване", "Alerte dès qu’un direct commence", "Meld zodra een stream begint", "التنبيه فور بدء البث"),
    ("notifications_mosque_sound", "Bildirim sesi", "Notification sound", "Звук за известие", "Son de notification", "Meldingsklank", "صوت الإشعار"),
    ("notifications_mosque_sound_body", "Telefonun standart bildirim sesi kullanılır; ezan çalınmaz.", "Uses the phone’s standard notification sound; never the adhan.", "Използва стандартния звук на телефона; никога езан.", "Utilise le son standard du téléphone ; jamais l’adhan.", "Gebruikt de standaardmeldingsklank; nooit de adhan.", "يستخدم صوت الإشعار القياسي؛ لا يُشغَّل الأذان أبدًا."),
    ("notifications_mosque_vibration_body", "Cami bildirimiyle birlikte kısa titreşim", "Short vibration with the mosque notification", "Кратка вибрация с известието", "Vibration courte avec la notification", "Korte trilling bij de melding", "اهتزاز قصير مع إشعار المسجد"),
    ("notifications_mosque_disable_all", "Bütün cami bildirimlerini kapat", "Turn off all mosque notifications", "Изключи всички известия от джамията", "Désactiver toutes les notifications de la mosquée", "Alle moskeemeldingen uitschakelen", "إيقاف كل إشعارات المسجد"),

    # --- Control section ---
    ("notifications_permission_title", "Bildirim izni", "Notification permission", "Разрешение за известия", "Autorisation de notification", "Meldingsmachtiging", "إذن الإشعارات"),
    ("notifications_exact_alarm_title", "Kesin alarm izni", "Exact alarm permission", "Разрешение за точни аларми", "Autorisation d’alarme exacte", "Precieze wekkermachtiging", "إذن المنبّه الدقيق"),
    ("notifications_minutes_decrease", "Hatırlatmayı bir dakika azalt", "Decrease the reminder by one minute", "Намали напомнянето с една минута", "Réduire le rappel d’une minute", "Herinnering met één minuut verlagen", "تقليل التذكير دقيقة واحدة"),
    ("notifications_minutes_increase", "Hatırlatmayı bir dakika artır", "Increase the reminder by one minute", "Увеличи напомнянето с една минута", "Augmenter le rappel d’une minute", "Herinnering met één minuut verhogen", "زيادة التذكير دقيقة واحدة"),
    ("notifications_minutes_hint", "1–120 dakika", "1–120 minutes", "1–120 минути", "1–120 minutes", "1–120 minuten", "1–120 دقيقة"),
    ("notifications_pre_reminder_title", "Önceden bildir", "Notify before", "Извести по-рано", "Prévenir avant", "Vooraf melden", "التنبيه مسبقًا"),

    # --- Small state labels ---
    ("state_granted", "Verildi", "Granted", "Разрешено", "Accordé", "Toegestaan", "ممنوح"),
    ("state_missing", "Eksik", "Missing", "Липсва", "Manquant", "Ontbreekt", "مفقود"),
    ("state_ok", "Tamam", "OK", "ОК", "OK", "OK", "تم"),
    ("state_action_needed", "İşlem gerekli", "Action needed", "Нужно действие", "Action requise", "Actie nodig", "إجراء مطلوب"),
    ("state_on", "Açık", "On", "Вкл.", "Activé", "Aan", "مفعّل"),
    ("state_off", "Kapalı", "Off", "Изкл.", "Désactivé", "Uit", "متوقف"),
    ("settings_notifications_center_body", "Namaz, cami bildirimleri, izinler ve test", "Prayer, mosque notifications, permissions and test", "Молитви, известия от джамията, разрешения и тест", "Prières, notifications de la mosquée, autorisations et test", "Gebeden, moskeemeldingen, machtigingen en test", "الصلاة وإشعارات المسجد والأذونات والاختبار"),

    # --- Home notification centre ---
    ("home_notifications_title", "Cami Bildirimleri", "Mosque notifications", "Известия от джамията", "Notifications de la mosquée", "Moskeemeldingen", "إشعارات المسجد"),
    ("home_progress_label", "Sonraki vakte ilerleme", "Progress to the next prayer", "Напредък до следващата молитва", "Progression vers la prochaine prière", "Voortgang naar het volgende gebed", "التقدّم نحو الصلاة التالية"),
    ("home_notifications_see_all", "Tümünü Gör", "See all", "Виж всички", "Tout voir", "Alles bekijken", "عرض الكل"),
    ("home_notifications_empty", "Henüz yeni cami bildirimi yok.", "No new mosque notifications yet.", "Все още няма нови известия от джамията.", "Aucune nouvelle notification de la mosquée pour le moment.", "Nog geen nieuwe moskeemeldingen.", "لا توجد إشعارات مسجد جديدة بعد."),
    ("home_notifications_disabled_hint", "Cami bildirimleri kapalı. Ayarlar → Bildirim Ayarları.", "Mosque notifications are off. Settings → Notification settings.", "Известията от джамията са изключени. Настройки → Известия.", "Notifications de la mosquée désactivées. Réglages → Notifications.", "Moskeemeldingen staan uit. Instellingen → Meldingsinstellingen.", "إشعارات المسجد متوقفة. الإعدادات ← إعدادات الإشعارات."),
    ("mosque_notifications_title", "Cami Bildirimleri", "Mosque notifications", "Известия от джамията", "Notifications de la mosquée", "Moskeemeldingen", "إشعارات المسجد"),
    ("mosque_notifications_subtitle", "Balkan Cami paylaşımları ve canlı yayınları", "Balkan Cami posts and live streams", "Публикации и предавания на Balkan Cami", "Publications et directs de Balkan Cami", "Berichten en livestreams van Balkan Cami", "منشورات وبثوث Balkan Cami"),
    ("mosque_notifications_empty", "Henüz yeni cami bildirimi yok.", "No new mosque notifications yet.", "Все още няма нови известия от джамията.", "Aucune nouvelle notification de la mosquée pour le moment.", "Nog geen nieuwe moskeemeldingen.", "لا توجد إشعارات مسجد جديدة بعد."),
    ("mosque_notifications_empty_body", "Balkan Cami yeni bir paylaşım yaptığında burada görünecek.", "New Balkan Cami posts will appear here.", "Нови публикации на Balkan Cami ще се показват тук.", "Les nouvelles publications de Balkan Cami apparaîtront ici.", "Nieuwe berichten van Balkan Cami verschijnen hier.", "ستظهر منشورات Balkan Cami الجديدة هنا."),
    ("mosque_notifications_unread", "%1$d okunmamış bildirim", "%1$d unread notifications", "%1$d непрочетени известия", "%1$d notifications non lues", "%1$d ongelezen meldingen", "%1$d إشعارات غير مقروءة"),
    ("mosque_notifications_mark_all_read", "Tümünü okundu işaretle", "Mark all as read", "Маркирай всички като прочетени", "Tout marquer comme lu", "Alles als gelezen markeren", "تعليم الكل كمقروء"),
    ("mosque_notifications_offline", "Çevrimdışısınız; kayıtlı bildirim geçmişi gösteriliyor.", "You are offline; the saved notification history is shown.", "Офлайн сте; показва се запазената история.", "Vous êtes hors ligne ; l’historique enregistré est affiché.", "U bent offline; de opgeslagen geschiedenis wordt getoond.", "أنت غير متصل؛ يُعرض سجل الإشعارات المحفوظ."),
    ("mosque_notifications_refresh", "Bildirimleri yenile", "Refresh notifications", "Обнови известията", "Actualiser les notifications", "Meldingen vernieuwen", "تحديث الإشعارات"),

    # --- Qibla location requirements ---
    ("qibla_permission_required", "Kıble yönünü belirlemek için konum erişimi gereklidir.", "Location access is required to determine the qibla direction.", "За определяне на посоката на кибла е необходим достъп до местоположението.", "L’accès à la localisation est nécessaire pour déterminer la qibla.", "Locatietoegang is nodig om de qibla te bepalen.", "مطلوب الوصول إلى الموقع لتحديد اتجاه القبلة."),
    ("qibla_location_unavailable", "Mevcut konumunuz alınamadı.", "Your current location could not be obtained.", "Текущото ви местоположение не може да бъде получено.", "Votre position actuelle n’a pas pu être obtenue.", "Uw huidige locatie kon niet worden bepaald.", "تعذّر الحصول على موقعك الحالي."),
    ("qibla_enable_location", "Konumu Etkinleştir", "Enable location", "Включи местоположението", "Activer la localisation", "Locatie inschakelen", "تفعيل الموقع"),
    ("qibla_retry", "Tekrar Dene", "Try again", "Опитай отново", "Réessayer", "Opnieuw proberen", "إعادة المحاولة"),
    ("qibla_position_unknown", "Konum alınamadı", "Location unavailable", "Местоположението е недостъпно", "Position indisponible", "Locatie niet beschikbaar", "الموقع غير متاح"),

    # --- Donation account type (translated label, bank data unchanged) ---
    ("donation_account_type_value", "İşletme/hayır kurumu", "Business/charity organization", "Фирма/благотворителна организация", "Entreprise/organisme caritatif", "Bedrijf/liefdadigheidsorganisatie", "شركة/منظمة خيرية"),
    ("qibla_gps_accuracy_label", "GPS doğruluğu", "GPS accuracy", "GPS точност", "Précision GPS", "GPS-nauwkeurigheid", "دقة GPS"),
    ("qibla_location_services_off", "Konum servisleri kapalı. Kıble için konumu açın.", "Location services are off. Turn on location for the qibla.", "Услугите за местоположение са изключени. Включете местоположението за кибла.", "Les services de localisation sont désactivés. Activez la localisation pour la qibla.", "Locatiediensten staan uit. Zet locatie aan voor de qibla.", "خدمة الموقع مغلقة. شغّل الموقع لتحديد القبلة."),
    ("qibla_open_settings", "Ayarları Aç", "Open settings", "Отвори настройки", "Ouvrir les paramètres", "Instellingen openen", "فتح الإعدادات"),
    ("qibla_refresh_location", "Konumu Yenile", "Refresh location", "Обнови местоположението", "Actualiser la position", "Locatie vernieuwen", "تحديث الموقع"),
    ("sound_full_adhan", "Tam Ezan", "Full Adhan", "Пълен езан", "Adhan complet", "Volledige adhan", "الأذان الكامل"),
    ("sound_full_adhan_body", "Ezan kaydı baştan sona okunur.", "The complete adhan recording is played.", "Пълният запис на езана се възпроизвежда.", "L\\'enregistrement complet de l\\'adhan est lu.", "De volledige adhan-opname wordt afgespeeld.", "يُشغَّل تسجيل الأذان كاملاً."),
]
