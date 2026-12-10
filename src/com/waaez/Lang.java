package com.waaez;

import android.content.Context;
import android.content.res.Configuration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Tiny in-code translation table (Arabic default, English) and number formatting. */
final class Lang {
    static String cur = "ar";
    private static final Map<String, String[]> M = new HashMap<>();
    private static void p(String k, String ar, String en) { M.put(k, new String[]{ar, en}); }

    static {
        p("app", "واعظ", "Wa'iz");
        p("st_src_wiki", "ويكيبيديا", "Wikipedia");
        p("st_src_ws", "ويكي مصدر", "Wikisource");
        p("st_src_ar", "أرشيف.org (صوت)", "archive.org (audio)");
        p("st_type_text", "نص", "text");
        p("st_type_audio", "صوت", "audio");
        p("st_multi", "نتائج من ويكيبيديا وويكي مصدر وأرشيف.org", "Results from Wikipedia, Wikisource and archive.org");
        p("st_chars", "حرفًا", "chars");
        p("tagline", "مواقيت الصلاة والأذان", "Prayer times & Adhan");
        p("my_location", "موقعي الحالي", "My location");
        p("next_prayer", "الصلاة القادمة", "Next prayer");
        p("today_times", "مواقيت اليوم", "Today's times");
        p("fajr", "الفجر", "Fajr"); p("sunrise", "الشروق", "Sunrise"); p("dhuhr", "الظهر", "Dhuhr");
        p("asr", "العصر", "Asr"); p("maghrib", "المغرب", "Maghrib"); p("isha", "العشاء", "Isha");
        p("am", "ص", "AM"); p("pm", "م", "PM");
        p("tile_adhan", "الأذان", "Adhan"); p("tile_quran", "القرآن", "Quran"); p("tile_adhkar", "الأذكار", "Adhkar");
        p("tile_tasbeeh", "السبحة", "Tasbeeh"); p("tile_salawat", "الصلاة على النبي", "Salawat");
        p("tile_mawaiz", "المواعظ", "Exhortations");
        p("tile_radio", "الراديو", "Radio");
        p("tile_hadiths", "الأحاديث", "Hadiths");
        p("tile_stories", "قصص الصحابة", "Companions");
        p("tile_qibla", "القبلة", "Qibla");
        p("hd_title", "الأحاديث النبوية", "Prophetic hadiths");
        p("hd_chapters", "الأبواب", "Chapters");
        p("hd_hadiths", "حديثًا", "hadiths");
        p("hd_search_hint", "ابحث في الأحاديث", "Search the hadiths");
        p("hd_no_results", "لا توجد نتائج. جرّب كلمة أخرى.", "No results. Try another word.");
        p("hd_in_chapter", "حديثًا في هذا الباب", "hadiths in this chapter");
        p("hd_foot", "إجمالي الأحاديث المحفوظة:", "Total hadiths stored:");
        p("hd_grade", "الدرجة", "Grade");
        p("hd_ref", "المرجع", "Reference");
        p("hd_expl", "الشرح", "Explanation");
        p("hd_copy", "نسخ", "Copy");
        p("hd_share", "مشاركة", "Share");
        p("hd_copied", "تم النسخ", "Copied");
        p("hd_settings", "إعدادات الأحاديث", "Hadith settings");
        p("hd_font", "حجم خط الحديث", "Hadith text size");
        p("hd_show_expl", "إظهار التخريج والدرجة مع الحديث", "Show the takhrij and grade with the hadith");
        p("hd_preview", "قال رسول الله صلى الله عليه وسلم: إنما الأعمال بالنيات.", "The Prophet, peace be upon him, said: deeds are but by intention.");
        p("hd_settings_note", "الأبواب / الأحاديث المحفوظة:", "Chapters / hadiths stored:");
        p("st_title", "قصص الصحابة", "Stories of the companions");
        p("st_search_hint", "ابحث باسم الصحابي أو موضوع", "Search a companion or a topic");
        p("st_settings", "إعدادات القصص", "Story settings");
        p("st_source", "المصدر", "Source");
        p("st_listen", "استماع", "Listen");
        p("st_download", "تحميل", "Download");
        p("st_downloaded", "محفوظ", "Saved");
        p("st_downloading", "جارٍ التحميل…", "Downloading…");
        p("st_quality", "جودة التحميل الافتراضية", "Default download quality");
        p("st_use", "مصادر البحث", "Search sources");
        p("st_use_all", "المحفوظة والإنترنت", "Stored and online");
        p("st_use_local", "المحفوظة فقط", "Stored only");
        p("st_use_online", "الإنترنت فقط", "Online only");
        p("st_searching", "جارٍ البحث…", "Searching…");
        p("st_no_results", "لا توجد نتائج. جرّب اسمًا أو موضوعًا آخر.", "No results. Try another name or topic.");
        p("st_no_net", "لا يوجد اتصال بالإنترنت. البحث في المحفوظات فقط.", "No internet connection. Searching the stored set only.");
        p("st_playing", "جارٍ التشغيل…", "Playing…");
        p("st_play_failed", "تعذر التشغيل.", "Could not play.");
        p("st_bundled", "من القصص المحفوظة", "From the stored stories");
        p("st_online", "من الإنترنت", "From the internet");
        p("st_settings_note", "البحث يجد القصص المحفوظة داخل التطبيق، ويبحث أيضًا في تسجيلات الصوت على الإنترنت، ويمكن تحميلها والاستماع لها بعد ذلك بدون إنترنت.", "Search finds the stories stored in the app and also searches online audio recordings, which can be downloaded and then played without internet.");
        p("qb_title", "القبلة", "Qibla");
        p("qb_bearing", "اتجاه القبلة", "Qibla bearing");
        p("qb_distance", "المسافة إلى مكة", "Distance to Makkah");
        p("qb_aligned", "أنت في اتجاه القبلة", "You are facing the Qibla");
        p("qb_calibrate", "دقة الحساس منخفضة. حرّك الهاتف على شكل رقم ٨ للمعايرة.", "Sensor accuracy is low. Move the phone in a figure eight to calibrate.");
        p("qb_no_compass", "هاتفك لا يحتوي على بوصلة. استخدم الزاوية بالدرجات.", "Your phone has no compass. Use the bearing in degrees.");
        p("qb_no_loc", "لم يُحدد الموقع بعد. اضغط لتحديد موقعك.", "No location yet. Tap to set your location.");
        p("qb_location", "الموقع", "Location");
        p("qb_north", "ش", "N");
        p("qb_km", "كم", "km");
        p("qb_deg", "درجة", "deg");
        p("qb_hint", "وجّه أعلى الهاتف إلى العلامة الذهبية.", "Point the top of the phone at the gold mark.");
        p("rd_title", "الراديو", "Radio");
        p("rd_settings", "إعدادات الراديو", "Radio settings");
        p("rd_now", "يُشغّل الآن", "Now playing");
        p("rd_stop", "إيقاف", "Stop");
        p("rd_buffering", "جارٍ التحميل…", "Buffering…");
        p("rd_stopped", "متوقف", "Stopped");
        p("rd_error", "تعذر تشغيل الإذاعة. جرّب محطة أخرى أو تحقق من الاتصال.", "Could not play the station. Try another one or check the connection.");
        p("rd_no_net", "لا يوجد اتصال بالإنترنت. الراديو يحتاج اتصالًا للتشغيل.", "No internet connection. The radio needs a connection.");
        p("rd_none_playing", "لم تُختر محطة", "No station playing");
        p("rd_stations", "المحطات", "Stations");
        p("rd_sleep", "مؤقت النوم", "Sleep timer");
        p("rd_sleep_off", "إيقاف المؤقت", "Turn the timer off");
        p("rd_sleep_need", "شغّل محطة أولًا ثم اضبط المؤقت.", "Start a station first, then set the timer.");
        p("rd_continue", "متابعة", "Continue");
        p("rd_mobile", "تنبيه استخدام بيانات الجوال", "Warn on mobile data");
        p("rd_mobile_msg", "أنت تستخدم بيانات الجوال، وسيستهلك البث من باقتك. هل تريد المتابعة؟", "You are on mobile data and the stream will use your data plan. Continue?");
        p("rd_default", "المحطة الافتراضية", "Default station");
        p("rd_auto", "التشغيل التلقائي عند فتح الراديو", "Autoplay when the radio opens");
        p("rd_quality", "جودة البث", "Stream quality");
        p("rd_quality_one", "كل المحطات المتاحة تبث بجودة واحدة.", "Every station available broadcasts a single stream.");
        p("rd_high", "عالية", "High");
        p("rd_low", "موفرة للبيانات", "Data saving");
        p("rd_none", "لا شيء", "None");
        p("rd_settings_note", "المحطات تُبث عبر الإنترنت، فتحتاج اتصالًا. التشغيل يستمر وأنت خارج الشاشة، ويمكنك الإيقاف المؤقت أو الإيقاف النهائي من الإشعار أو من هذه الشاشة. وإذا أغلقت التطبيق من قائمة التطبيقات يتوقف التشغيل.",
            "Stations stream over the internet, so a connection is needed. Playback keeps going while you are outside this screen, and can be paused or stopped from the notification or from this screen. Closing the app from the recent-apps list stops it.");
        p("pre_after", "بعد", "in");
        p("mw_title", "المواعظ", "Exhortations");
        p("mw_note", "مواعظ مختارة محفوظة داخل التطبيق تعمل بدون إنترنت، وتذكير دوري بموعظة، وبحث في الخطب والدروس على الإنترنت.",
            "Selected exhortations stored in the app and available offline, a periodic reminder, and a search over sermons online.");
        p("mw_search", "بحث", "Search");
        p("mw_search_hint", "ابحث عن موعظة أو خطبة", "search for a sermon");
        p("mw_searching", "جارٍ البحث…", "Searching…");
        p("mw_no_results", "لا توجد نتائج. جرّب كلمة أخرى.", "No results. Try another word.");
        p("mw_search_offline", "تعذر الاتصال بالإنترنت.", "No internet connection.");
        p("mw_from_bundle", "من المواعظ المحفوظة", "From the stored exhortations");
        p("mw_from_archive", "خطب ودروس صوتية ومرئية من الإنترنت", "Audio and video sermons from the internet");
        p("mw_get", "الحصول على", "Get one");
        p("mw_get_on", "إيقاف التذكير", "Stop the reminder");
        p("mw_interval", "الفاصل بين التذكيرات", "Interval between reminders");
        p("mw_quality", "جودة التحميل الافتراضية", "Default download quality");
        p("mw_settings", "إعدادات المواعظ", "Exhortation settings");
        p("mw_settings_note", "التذكير يرسل موعظة واحدة كل الفاصل الذي تختاره، ويعمل بعد إغلاق التطبيق.",
            "The reminder sends one exhortation each interval, and works after the app is closed.");
        p("mw_src_audio", "البحث في الخطب الصوتية والمرئية", "Search audio and video sermons");
        p("mw_src_text", "البحث في المواعظ المحفوظة", "Search stored exhortations");
        p("mw_loading", "جارٍ تحميل الملفات…", "Loading files…");
        p("mw_no_files", "لا توجد ملفات قابلة للتشغيل في هذا العنصر.", "No playable files in this item.");
        p("mw_playing", "جارٍ التشغيل…", "Playing…");
        p("mw_play_failed", "تعذر التشغيل.", "Could not play.");
        p("mw_download", "تحميل", "Download");
        p("mw_saved", "محفوظ", "Saved");
        p("mw_failed_short", "فشل", "Failed");
        p("mw_failed", "تعذر تحميل المواعظ.", "Could not load the exhortations.");
        p("mw_expl", "الشرح", "Explanation");
        p("mw_q_note", "الملفات مرتبة حسب الجودة المختارة في الإعدادات، ويمكنك اختيار أي ملف.",
            "Files are sorted by the quality chosen in settings; you can still pick any file.");
        p("settings", "الإعدادات", "Settings");
        p("soon", "قريبًا", "Coming soon");
        p("soon_note", "هذا القسم قيد التطوير. هذه شاشة مؤقتة وستُستبدل في التحديث القادم.", "This section is under development. This is a temporary screen and will be replaced in a coming update.");
        p("hijri_suffix", "هـ", "AH");
        p("remaining_ar", "باقي ", "");
        // onboarding
        p("ob_title_perm", "أذونات التطبيق", "App permissions");
        p("ob_perm_note", "تساعد هذه الأذونات على تشغيل الأذان في وقته حتى لو كان التطبيق مغلقًا. يمكنك تخطي أي إذن وتفعيله لاحقًا.", "These permissions let the adhan play on time even when the app is closed. You can skip any of them and enable it later.");
        p("perm_loc", "الموقع (لحساب المواقيت تلقائيًا)", "Location (to compute times automatically)");
        p("perm_notif", "الإشعارات (لتنبيهات الأذان)", "Notifications (for adhan alerts)");
        p("perm_alarm", "المنبهات الدقيقة (لتوقيت الأذان بالثانية)", "Exact alarms (for precise adhan timing)");
        p("allow", "السماح", "Allow"); p("allowed", "مفعّل", "Enabled");
        p("continue", "متابعة", "Continue"); p("save", "حفظ", "Save"); p("cancel", "إلغاء", "Cancel");
        p("ob_title_lang", "اختر اللغة", "Choose language");
        p("lang_ar", "العربية", "Arabic (العربية)"); p("lang_en", "English (الإنجليزية)", "English");
        p("ob_title_loc", "اختر موقعك", "Choose your location");
        p("loc_auto", "تحديد الموقع تلقائيًا", "Detect location automatically");
        p("loc_manual", "اختيار الموقع يدويًا", "Choose location manually");
        p("loc_finding", "جارٍ تحديد موقعك...", "Finding your location...");
        p("loc_failed", "تعذر تحديد الموقع. تأكد من تشغيل الموقع أو اختر يدويًا.", "Could not find your location. Make sure location is on, or choose manually.");
        p("loc_current", "الموقع الحالي: ", "Current location: ");
        p("loc_none", "لم يتم اختيار موقع بعد", "No location chosen yet");
        p("pick_country", "اختر الدولة", "Choose country"); p("pick_state", "اختر المحافظة / المنطقة", "Choose governorate / region");
        p("loc_saved", "تم حفظ الموقع", "Location saved");
        p("need_loc", "اختر موقعك أولًا", "Please choose a location first");
        // adhan screen / settings
        p("pset_enable", "تفعيل التنبيه", "Enable alert");
        p("pset_volume", "مستوى صوت الأذان", "Adhan volume");
        p("pset_sun_sound", "تنبيه صوتي عند الشروق", "Sunrise sound alert");
        p("pset_sun_vol", "مستوى صوت تنبيه الشروق", "Sunrise alert volume");
        p("sun_body", "حان وقت الشروق", "It is sunrise");
        p("pset_pre", "تذكير قبل الصلاة", "Reminder before prayer");
        p("pset_muezzin", "المؤذن", "Muezzin");
        p("pset_dua", "دعاء بعد الأذان", "Dua after the adhan");
        p("pset_iqama", "الإقامة (بعد ١٠ دقائق من الأذان)", "Iqama (10 minutes after the adhan)");
        p("more_muezzins", "تحميل المزيد من أصوات المؤذنين", "Download more muezzin voices");
        p("apply_title", "تطبيق الإعدادات", "Apply settings");
        p("apply_msg", "هل تريد تطبيق هذه الإعدادات على كل أوقات الصلاة أم على هذا الوقت فقط؟", "Apply these settings to all prayer times or only this one?");
        p("apply_all", "كل الأوقات", "All times"); p("apply_one", "هذا الوقت فقط", "This one only");
        p("saved", "تم الحفظ", "Saved");
        p("listen", "استماع", "Listen"); p("stop", "إيقاف", "Stop"); p("choose", "اختيار", "Select");
        p("sound_missing", "ملف الصوت غير متوفر بعد", "Sound file not available yet");
        p("muez_list_title", "أصوات المؤذنين", "Muezzin voices");
        p("muez_d1", "الشيخ عبد الله كامل", "Sheikh Abdullah Kamel");
        p("muez_d2", "الشيخ أحمد النفيس", "Sheikh Ahmed El-Nafis");
        p("muez_more_note", "أصوات مؤذنين مسجّلة ومتاحة للاستماع ثم التحميل. الاستماع يحتاج إنترنت، وبعد التحميل يعمل الأذان بدون إنترنت ويصبح الصوت متاحًا لكل أوقات الصلاة.", "Recorded muezzin voices: listen first, then download. Listening needs internet; once downloaded the adhan plays offline and the voice can be used for any prayer.");
        p("download", "تحميل", "Download");
        p("downloading", "جارٍ التحميل", "Downloading");
        p("downloaded", "تم التحميل", "Downloaded");
        p("download_failed", "تعذر التحميل. تحقق من الإنترنت وحاول مرة أخرى.", "Download failed. Check your connection and try again.");
        p("download_first", "حمّل الصوت أولًا ثم اختره.", "Download the voice first, then select it.");
        p("sound_failed", "تعذر تشغيل الصوت. تحقق من الإنترنت.", "Could not play the sound. Check your connection.");
        p("loading", "جارٍ التشغيل", "Loading");
        p("stream_fallback", "تعذر التشغيل المباشر، جارٍ تحميل الصوت لتشغيله.", "Direct playback failed; downloading the sound to play it.");
        p("pset_style", "شكل الأذان", "Adhan style");
        p("style_full", "الأذان كامل", "Full adhan");
        p("style_two", "تكبيرتان فقط", "Two takbirs only");
        p("style_notify", "إشعار فقط بدون صوت", "Notification only, no sound");
        p("style_note", "«تكبيرتان فقط» بيشغّل أول تكبيرتين من صوت المؤذن المختار، و«إشعار فقط» بيظهر تنبيه بدون صوت.", "Two takbirs plays the first two takbirs of the chosen voice; notification only shows an alert with no sound.");
        p("muez_local", "صوت من الجهاز", "Sound from this phone");
        p("add_from_device", "إضافة صوت من الجهاز", "Add a sound from this phone");
        p("add_from_device_note", "اختار ملف صوت من موبايلك (mp3 أو m4a أو wav). الملف بيتحفظ جوه التطبيق ويبقى مؤذن تختاره لأي صلاة، ويشتغل بدون إنترنت.", "Pick an audio file from your phone (mp3, m4a or wav). It is copied into the app and becomes a muezzin you can choose for any prayer, and it works offline.");
        p("muez_mine", "أصواتي", "My sounds");
        p("local_tag", "من جهازك", "From your phone");
        p("local_added", "تمت إضافة الصوت واختياره", "Sound added and selected");
        p("local_failed", "تعذر إضافة الملف. جرّب ملف صوت تاني.", "Could not add that file. Try another audio file.");
        p("local_bad", "الملف ده مش قابل للتشغيل.", "That file cannot be played.");
        p("local_copying", "جارٍ نسخ الصوت…", "Copying the sound…");
        // adhkar
        p("adhkar_note", "النصوص من «حصن المسلم» للشيخ سعيد بن علي بن وهف القحطاني، وأذكار الصباح والمساء من قاعدة بيانات أذكار الصباح والمساء المفتوحة.", "Texts from Hisn al-Muslim by Sheikh Sa'id al-Qahtani; morning and evening adhkar from the open Morning & Evening Adhkar database.");
        p("adhkar_repeat", "التكرار", "Repeat");
        p("adhkar_missing", "تعذر تحميل نصوص الأذكار.", "Could not load the adhkar texts.");
        p("adhkar_settings", "إعدادات الأذكار", "Adhkar settings");
        p("adhkar_settings_note", "ثلاثة أقسام فقط لها جدول: أذكار الصباح، وأذكار المساء، وأذكار النوم. شغّل ما تريده واختر وقته: يعمل الصوت وحده في ذلك الوقت حتى لو كان التطبيق مغلقًا.", "Only three sets have a schedule: morning, evening and sleep adhkar. Turn one on and pick its time: the audio plays on its own at that time, even with the app closed.");
        p("adhkar_read", "قراءة الأذكار", "Read the adhkar");
        p("adhkar_listen_note", "يمكنك سماع القسم كاملًا بصوته، أو قراءته سطرًا سطرًا أدناه.", "Listen to the whole set, or read it line by line below.");
        p("adhkar_no_audio", "الصوت غير متوفر لهذا القسم", "No audio available for this set");
        p("adhkar_playing", "جارٍ تشغيل الأذكار", "Playing the adhkar");
        p("adhkar_off", "موقوف", "Off");
        p("adhkar_after", "بعد", "After");
        p("adhkar_fixed", "وقت محدد", "A fixed time");
        p("adhkar_time_title", "وقت الأذكار", "Adhkar time");
        // tasbeeh / salawat
        p("tasbeeh_title", "السبحة", "Tasbeeh"); p("reset", "تصفير العداد", "Reset");
        p("tap_hint", "اضغط للتسبيح", "Tap to count");
        p("sal_title", "التذكير بالصلاة على النبي", "Salawat reminder");
        p("sal_on", "تفعيل التذكير", "Enable reminder"); p("sal_interval", "الفاصل بين التذكيرات", "Interval between reminders");
        p("sal_text", "اللهم صلِّ وسلِّم على نبينا محمد ﷺ", "O Allah, send blessings and peace upon our Prophet Muhammad ﷺ");
        p("sal_text2", "صلى الله عليه وسلم", "Peace and blessings be upon him");
        p("sal_note", "يعمل التذكير بالصوت المرفق، ويحتاج أن يسمح الهاتف للتطبيق بالإشعارات والمنبهات.", "The reminder uses the bundled sound and needs notification and alarm permission on your phone.");
        p("pset_pre_when", "وقت التذكير قبل الصلاة", "Reminder time before prayer");
        p("pset_pre_sound", "صوت التذكير", "Reminder sound");
        p("pset_pre_sound_note", "اضغط على الصوت تسمعه وتختاره. كل صلاة ليها صوتها، والشروق مالوش تذكير.",
            "Tap a sound to hear it and choose it. Each prayer has its own; sunrise has no reminder.");
        p("pre_s_fajr", "صوت الفجر", "Fajr sound");
        p("pre_s_dhuhr", "صوت الظهر", "Dhuhr sound");
        p("pre_s_asr", "صوت العصر", "Asr sound");
        p("pre_s_maghrib", "صوت المغرب", "Maghrib sound");
        p("pre_s_isha", "صوت العشاء", "Isha sound");
        p("pre_s_old", "الصوت السابق (واحد لكل الصلوات)", "The earlier sound (one for all prayers)");
        p("fs_now", "حان الآن وقت الصلاة", "It is time for prayer");
        p("fs_stop", "إيقاف الأذان", "Stop the adhan");
        p("set_flip", "اقلب التليفون على وشه لإسكات الأذان", "Flip the phone face down to silence the adhan");
        p("set_silent", "صامت وقت الأذان", "Silent at prayer time");
        p("set_silent_note", "التليفون يبقى صامت أول ما يدخل وقت الصلاة، وبعد المدة اللي تختارها بيرجع زي ما كان. لو غيّرت الصوت بنفسك في نص المدة التطبيق بيسيب اختيارك، ولو النظام أجّل الرجوع بيعيد المحاولة لوحده. والشروق مالوش أذان فمالوش صامت.",
            "The phone goes silent when a prayer begins and returns to how it was after the time you choose. If you change the sound yourself during that time your choice stays, and if the system delays the return the app keeps retrying. Sunrise has no adhan, so it never silences.");
        p("sil_test", "جرّب الصامت دقيقة", "Test silent for one minute");
        p("sil_test_msg", "التليفون هيفضل صامت دقيقة واحدة وبعدها يرجع لوحده. جرّب تقفل الشاشة أو تقفل التطبيق، وبعد الدقيقة شوف الصوت رجع ولا لأ.",
            "The phone will be silent for one minute and then return on its own. Try locking the screen or closing the app, then check after a minute that the sound is back.");
        p("sil_test_no", "الصامت مش هيشتغل غير لما يكون الهاتف سامح للتطبيق إنه يظبط منبه في ميعاد محدد. راجع إذن المنبهات والتذكيرات لـ«واعظ» في إعدادات الهاتف.",
            "Silent mode needs the phone to let the app set an alarm at an exact time. Check the alarms and reminders permission for the app in the phone settings.");
        p("sil_min_title", "مدة الصمت", "Silent for");
        p("sil_15", "ربع ساعة", "15 minutes");
        p("sil_30", "نص ساعة", "30 minutes");
        p("sil_perm_title", "إذن الوصول لعدم الإزعاج", "Do Not Disturb access");
        p("sil_perm_msg", "عشان التطبيق يسكّت التليفون وقت الصلاة، لازم تسمح له بالوصول لإعدادات عدم الإزعاج. من غير الإذن ده التطبيق مش هيقدر يغيّر صوت التليفون، والصامت مش هيشتغل.",
            "To silence the phone at prayer time, the app needs Do Not Disturb access. Without it the app cannot change the phone's sound, so silent mode will not work.");
        p("sil_perm_open", "افتح الإعدادات", "Open settings");
        p("set_flip_note", "إذا قلبت الهاتف على وجهه وهو يؤذّن يسكت فورًا، وإعادته لا تُعيد تشغيله.",
            "Turning the phone face down while the adhan plays silences it at once; turning it back does not start it again.");
        p("tile_qdl", "تحميل القرآن", "Quran audio");
        p("qdl_title", "تحميل القرآن الكريم", "Quran downloads");
        p("qdl_note", "اكتب اسم القارئ، زي «عبد الله كامل»، وهتلاقي مصاحف كاملة من أكتر من مصدر. التحميل بيشتغل والتطبيق مقفول، واللي بيخلص بيتشغل من غير نت.", "Type a reciter name and you get full mushafs from more than one source. Downloads keep going with the app closed, and what is downloaded plays without a network.");
        p("qdl_hint", "اسم القارئ", "Reciter name");
        p("qdl_search", "ابحث", "Search");
        p("qdl_searching", "بيدور...", "Searching...");
        p("qdl_results", "نتيجة", "results");
        p("qdl_none", "مفيش نتائج. جرّب اسم تاني أو اكتبه من غير «ال».", "No results. Try another spelling.");
        p("qdl_failed", "مش قادر يوصل للمصدر دلوقتي. جرّب تاني.", "Could not reach the source right now. Try again.");
        p("qdl_surahs", "سورة", "surahs");
        p("qdl_loading", "بيحمّل القائمة...", "Loading the list...");
        p("qdl_measuring", "بيحسب الحجم...", "Measuring the size...");
        p("qdl_total", "الحجم الكامل:", "Full size:");
        p("qdl_size_unknown", "الحجم لسه", "size pending");
        p("qdl_dl_all", "تحميل المصحف كامل", "Download the whole mushaf");
        p("qdl_pause", "إيقاف التحميل", "Pause downloads");
        p("qdl_download", "تحميل", "Download");
        p("qdl_queued", "في الانتظار", "queued");
        p("qdl_downloading", "بينزل", "downloading");
        p("qdl_error", "وقف — اضغط تاني للمحاولة", "failed — tap to retry");
        p("qdl_saved", "محفوظة", "saved");
        p("qdl_added", "اتضافوا للتحميل", "added to the queue");
        p("qdl_preparing", "بنجهّز التحميل", "Preparing the download");
        p("qdl_body", "تحميل القرآن الكريم", "Quran download");
        p("qdl_wait_wifi", "مستني واي فاي", "Waiting for Wi-Fi");
        p("qdl_paused", "التحميل متوقف", "Downloads paused");
        p("qdl_library", "المكتبة", "Library");
        p("qdl_settings", "إعدادات التحميل", "Download settings");
        p("qdl_wifi", "التحميل على واي فاي بس", "Download on Wi-Fi only");
        p("qdl_retry", "إعادة المحاولة لو النت قطع", "Retry if the connection drops");
        p("qdl_delete_all", "حذف كل اللي اتحمّل", "Delete all downloads");
        p("qdl_used", "المساحة المستخدمة:", "Storage used:");
        p("qdl_files", "ملف", "files");
        p("qdl_empty", "لسه مفيش حاجة اتحمّلت.", "Nothing downloaded yet.");
        p("qdl_share", "مشاركة", "Share");
        p("qdl_share_title", "مشاركة الملف", "Share the file");
        p("qdl_no_share", "مفيش تطبيق على الجهاز يقدر يفتح الملف ده.", "No app on the phone can open this file.");
        p("qdl_save_device", "حفظ في الجهاز", "Save to phone");
        p("qdl_saved_device", "في مجلد واعظ", "In the Wa'iz folder");
        p("qdl_save_failed", "مش قادر أحفظ في مجلد الجهاز دلوقتي.", "Could not save to the phone folder right now.");
        p("qdl_add_image", "أضف صورة للمكتبة", "Add an image to the library");
        p("qdl_images", "صور", "Images");
        p("qdl_view", "عرض", "Open");
        p("qdl_import_failed", "مش قادر أضيف الصورة دي.", "Could not add that image.");
        p("qdl_storage_perm", "محتاج إذن التخزين عشان أحفظ الملف على الجهاز.", "Storage permission is needed to save the file on the phone.");
        p("qdl_open_failed", "مفيش تطبيق يقدر يعرض الملف ده.", "No app can show this file.");
        p("qdl_items", "ملفات", "items");
        p("qdl_quality", "الجودة", "Quality");
        p("qdl_source", "المصدر", "Source");
        p("qdl_loading_results", "بندور في المصادر...", "Searching the sources...");
        p("qdl_no_results_title", "مفيش نتايج", "No results");
        p("qdl_added_toast", "اتحفظ في المكتبة", "Saved to the library");
        p("play", "تشغيل", "Play");
        p("delete", "حذف", "Delete");
        p("q_playing", "بيتشغّل", "Playing");
        p("unit_b", "بايت", "B");
        p("unit_kb", "كيلوبايت", "KB");
        p("unit_mb", "ميجا", "MB");
        p("unit_gb", "جيجا", "GB");
        p("surah", "سورة", "Surah");
        p("contact_us", "تواصل معنا", "Contact us");
        p("contact_no_app", "مفيش واتساب ولا متصفح على الجهاز. نزّل واتساب الأول.", "No WhatsApp or browser on this phone. Install WhatsApp first.");
        p("ch_adhan", "الأذان", "Adhan"); p("ch_rem", "تذكير الصلاة", "Prayer reminders"); p("ch_sal", "الصلاة على النبي", "Salawat");
        p("ch_upd", "تحديثات التطبيق", "App updates");
        p("ch_fast", "تذكير الصيام", "Fasting reminders");
        p("fast_mon", "صيام الاثنين", "Fasting Monday");
        p("fast_thu", "صيام الخميس", "Fasting Thursday");
        p("fast_white", "صيام الأيام البيض", "Fasting the white days");
        p("fast_tasua", "صيام تاسوعاء", "Fasting Tasua");
        p("fast_ashura", "صيام عاشوراء", "Fasting Ashura");
        p("fast_arafah", "صيام يوم عرفة", "Fasting the day of Arafah");
        p("fast_dhulhijjah", "صيام من أول تسع من ذي الحجة", "Fasting one of the first nine days of Dhu al-Hijjah");
        p("fast_shawwal", "صيام ست من شوال", "Fasting one of the six days of Shawwal");
        p("fast_tomorrow", "غدًا ", "Tomorrow: ");
        p("fast_and", " و", " and ");
        p("fast_notif_title", "تذكير بالصيام", "Fasting reminder");
        p("sal_sound_title", "صوت التذكير", "Reminder sound");
        p("sal_shuffle", "تشغيل عشوائي", "Shuffle");
        p("sal_shuffle_note", "لما التشغيل العشوائي يشتغل، كل تذكير بيشغّل مقطع مختلف من الأربعة بشكل عشوائي، ومش بيكرر نفس المقطع مرتين ورا بعض. لما تقفله بيرجع للصوت اللي اخترته.", "With shuffle on, each reminder plays a different one of the four clips at random, never the same one twice in a row. Turn it off and the sound you picked plays again.");
        p("upd_notif_title", "تحديث جديد لتطبيق واعظ", "A new update for واعظ");
        p("upd_notif_body", "نسخة جديدة جاهزة:", "A new version is ready:");
        p("rem_body", "بعد ١٠ دقائق: ", "In 10 minutes: ");
        p("adhan_body", "حان الآن وقت ", "It is now time for ");
        p("iqama_body", "إقامة صلاة ", "Iqama for ");
        // settings
        p("set_time", "الوقت والموقع", "Time & location"); p("set_adhan", "إعدادات الأذان", "Adhan settings"); p("set_general", "عام", "General");
        p("set_location", "الموقع", "Location"); p("set_method", "طريقة الحساب", "Calculation method");
        p("set_dst", "التوقيت الصيفي", "Daylight saving time"); p("set_dst_note", "عند الإيقاف تُحسب المواقيت بالتوقيت الشتوي دائمًا", "When off, times always use standard time");
        p("set_hijri", "تعديل التاريخ الهجري", "Hijri date adjustment"); p("set_lang", "اللغة", "Language");
        p("set_share", "مشاركة التطبيق", "Share the app");
        p("share_text", "جرّب تطبيق واعظ لمواقيت الصلاة والأذان (يعمل بدون إنترنت).", "Try Wa'iz, a prayer times and adhan app (works offline).");
        p("share_via", "مشاركة عبر", "Share via");
        p("day", "يوم", "day");
        p("alarm_perm_hint", "للسماح بتوقيت دقيق للأذان فعّل «المنبهات والتذكيرات» للتطبيق.", "For exact adhan timing, allow \"Alarms & reminders\" for the app.");
        p("notif_hint", "فعّل إذن الإشعارات من إعدادات الهاتف ليظهر التنبيه.", "Enable notification permission in phone settings so alerts appear.");
        // quran
        p("quran_title", "القرآن الكريم", "The Quran");
        p("quran_note", "نص القرآن كامل ويعمل بدون إنترنت، قراءة فقط بدون صوت.", "The full Quran text, offline. Reading only, no audio.");
        p("quran_riwaya", "الرواية", "Narration");
        p("quran_loading", "جارٍ تحميل النص…", "Loading the text…");
        p("quran_failed", "تعذر تحميل النص. أعد فتح الشاشة.", "Could not load the text. Reopen this screen.");
        p("quran_ayat", "آيات", "verses");
        p("quran_surah", "سورة", "Surah");
        p("quran_page", "صفحة", "Page");
        p("quran_prev", "السابق", "Previous");
        p("quran_next", "التالي", "Next");
        p("quran_resume", "متابعة القراءة", "Continue reading");
        // v12: background reminders + in-app update
        p("ok", "حسنًا", "OK");
        p("rel_title", "تشغيل التذكيرات في الخلفية", "Keep reminders running");
        p("rel_note", "التذكيرات (الأذان والتذكير قبل الصلاة والصلاة على النبي) تعمل والتطبيق مغلق إذا سمح الهاتف بذلك. الحالات التالية تمنعها، وكل واحدة تُصلح بضغطة.",
            "Reminders (adhan, pre-prayer and salawat) fire with the app closed when the phone allows it. Each item below can stop them, and each one is fixed with a tap.");
        p("rel_notif", "إذن الإشعارات", "Notification permission");
        p("rel_exact", "المنبهات الدقيقة (التنبيه في وقته بالضبط)", "Exact alarms (fires at the exact minute)");
        p("rel_batt", "استثناء من تحسين البطارية", "Battery optimization exemption");
        p("rel_on", "مفعّل", "On");
        p("rel_off", "غير مفعّل — اضغط", "Off — tap to fix");
        p("rel_auto", "التشغيل التلقائي", "Autostart");
        p("rel_auto_note", "بعض شركات الهواتف (شاومي وأوبو وفيفو وإنفينكس وتيكنو) تمنع التطبيق من العمل في الخلفية إلا إذا فعّلت له «التشغيل التلقائي». اضغط لفتح الشاشة وفعّل التطبيق.",
            "Some phone makers (Xiaomi, Oppo, Vivo, Infinix, Tecno) stop an app from running in the background unless you allow autostart. Tap to open that screen and allow it.");
        p("rel_test", "جرّب التذكير بعد دقيقة", "Test the reminder in one minute");
        p("rel_test_sent", "سيصل إشعار بعد دقيقة. أغلق التطبيق الآن وانتظره.",
            "A notification will arrive in one minute. Close the app now and wait for it.");
        p("rel_test_note", "لو وصل الإشعار والتطبيق مغلق فالتذكيرات تعمل كما يجب.",
            "If the notification arrives while the app is closed, the reminders are working.");
        p("rel_test_ok_title", "التذكير يعمل", "The reminder works");
        p("rel_test_ok_body", "وصل هذا الإشعار والتطبيق مغلق، فالتذكيرات تعمل في الخلفية.",
            "This notification arrived while the app was closed, so background reminders work.");
        p("rel_force_note", "ملاحظة: إذا أوقفت التطبيق بالقوة من إعدادات الهاتف («إيقاف») فلن تعمل التذكيرات حتى تفتحه مرة أخرى.",
            "Note: if you force-stop the app from the phone settings, reminders stay off until you open it again.");
        p("hint_rem", "التذكيرات قد لا تعمل والتطبيق مغلق — اضغط للإصلاح",
            "Reminders may not fire with the app closed — tap to fix");
        p("upd_title", "تحديث التطبيق", "App update");
        p("upd_check", "التحقق من التحديثات", "Check for updates");
        p("upd_none", "أنت على آخر إصدار", "You are on the latest version");
        p("upd_new", "يتوفر إصدار جديد:", "A new version is available:");
        p("upd_now", "فتح صفحة التحميل", "Open the download page");
        p("upd_page_note", "هيفتح التطبيق صفحة التحميل في المتصفح. نزّل الملف من هناك وبعدها اضغط عليه لتثبيت النسخة الجديدة فوق القديمة.",
            "The app opens the download page in the browser. Download the file there, then tap it to install the new version over the old one.");
        p("upd_open_failed", "تعذر فتح المتصفح.", "Could not open the browser.");
        p("upd_later", "لاحقًا", "Later");
        p("upd_no_net", "لا يوجد اتصال بالإنترنت، أو تعذر الوصول إلى خدمة التحديث.",
            "No internet connection, or the update service could not be reached.");
        p("upd_busy", "خدمة التحديثات مشغولة الآن. حاول بعد قليل.",
            "The update service is busy right now. Try again in a little while.");
        p("upd_dl_now", "تنزيل", "Download");
        p("upd_dl_note", "التطبيق هينزّل التحديث بنفسه ويوريك التقدم هنا، ومن غير ما يفتح أي موقع. أول ما يخلص هتلاقي إشعار «التنزيل اكتمل» في شريط الإشعارات، اضغط عليه ووافق على التثبيت. مفيش تثبيت من غير موافقتك.",
            "The app downloads the update itself and shows the progress here, without opening any website. When it finishes, tap the \"download complete\" notification and confirm the install. Nothing installs without your approval.");
        p("upd_dl_notif_title", "تنزيل تحديث واعظ", "Downloading the واعظ update");
        p("upd_dl_notif_desc", "التطبيق بينزّل التحديث", "Downloading the update");
        p("upd_dl_progress", "جاري التنزيل", "Downloading");
        p("upd_dl_wait", "جاري التحضير…", "Preparing…");
        p("upd_dl_stop", "إلغاء", "Cancel");
        p("upd_dl_done_title", "تم تنزيل التحديث", "Update downloaded");
        p("upd_dl_done_body", "التحديث نزل خلاص. هتلاقي إشعار «التنزيل اكتمل» في شريط الإشعارات، اضغط عليه ووافق على التثبيت. ولو مش لاقيه، افتح مدير الملفات ← التنزيلات واضغط على الملف.",
            "The update has been downloaded. Tap the \"download complete\" notification and confirm the install. If you cannot find it, open your file manager, then Downloads, and tap the file.");
        p("upd_dl_failed", "التنزيل ما كملش. جرّب تاني، ولو فضل مش شغال نزّل التحديث من صفحة التحميل.",
            "The download did not finish. Try again, and if it keeps failing download the update from the release page.");
        p("upd_dl_nospace", "المساحة على الموبايل مش كفاية للتنزيل. فضّي شوية مساحة وجرّب تاني.",
            "There is not enough free space for the download. Free some space and try again.");
        p("upd_dl_page", "فتح صفحة التحميل", "Open the download page");
        p("set_update", "التحديث والتذكيرات", "Update & reminders");
        p("set_version", "الإصدار", "Version");
        // v13: media notification with pause / stop for long playback
        p("ch_media", "التشغيل الصوتي", "Audio playback");
        p("pause", "إيقاف مؤقت", "Pause");
        p("resume", "متابعة", "Resume");
        p("paused", "متوقف مؤقتًا", "Paused");
    }

    static void init(Context c) { cur = Store.s(c, "lang", "ar"); }
    static boolean ar() { return "ar".equals(cur); }

    static Locale locale() { return new Locale(cur); }

    static Context wrap(Context b) {
        init(b);
        Locale l = locale();
        try {
            Locale.setDefault(l);
            Configuration cf = new Configuration(b.getResources().getConfiguration());
            cf.setLocale(l);
            cf.setLayoutDirection(l);
            return b.createConfigurationContext(cf);
        } catch (Exception e) {
            return b;
        }
    }

    static String t(String k) {
        String[] v = M.get(k);
        if (v == null) return k;
        return ar() ? v[0] : v[1];
    }

    static String dig(String s) {
        if (!ar()) return s;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') b.append((char) ('\u0660' + (ch - '0'))); else b.append(ch);
        }
        return b.toString();
    }
    static String num(long n) { return dig(String.valueOf(n)); }
}
