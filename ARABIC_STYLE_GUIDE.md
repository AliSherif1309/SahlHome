# Sahl Arabic UI style guide

Normative for all Sahl apps. Use concise, natural Modern Standard Arabic and the same terminology across screens. Translate meaning, not English word order. Use standalone action nouns for buttons and complete phrases in descriptions.

## Canonical glossary

| English | العربية |
| --- | --- |
| Settings | الإعدادات |
| Theme | المظهر |
| System default | افتراضي النظام |
| Light | فاتح |
| Dark | داكن |
| Language | اللغة |
| Updates | التحديثات |
| Check for updates | التحقق من التحديثات |
| Backup | النسخ الاحتياطي |
| Restore | استعادة |
| Export | تصدير |
| Import | استيراد |
| Save | حفظ |
| Cancel | إلغاء |
| Delete | حذف |
| Edit | تعديل |
| Add | إضافة |
| Done | تم |
| Close | إغلاق |
| Search | بحث |
| Notifications | الإشعارات |
| Snooze | غفوة |
| Reset | إعادة ضبط |
| Enable | تفعيل |
| Disable | تعطيل |
| Sahl Union | اتحاد سهل |

## Orthography and typography

- Write mandatory hamzas: إعدادات، إشعارات، إضافة، إلغاء، إغلاق، إنشاء، إيقاف، إظهار، إخفاء، إعادة، إرسال، إذن، أمس، أو، أكثر، أقل، أفضل، أسبوع. Preserve them after prefixes and the definite article.
- Distinguish ة from ه (قائمة، نسخة، مهمة، عادة، شاشة، لغة، نافذة) and ى from ي (على، إلى، حتى، أخرى، متى). Do not blindly replace legitimate words or names.
- **الاسم المنقوص النكرة المرفوع (Indefinite nominative defective nouns):** Always drop the final `ي` and write tanween kasr when the defective noun is indefinite and nominative (`باقٍ`، `جارٍ`، `خالٍ`، `تالٍ`، `سارٍ`), OR use the definite form (`المتبقي`، `التالي`، `الجاري`) or a verbal phrase (`يجري التحميل`). NEVER write colloquial/ungrammatical forms such as `جاري التحميل` or `باقي ...`.
- **التمييز الصارم بين الياء المنقوطة (`ي`) والألف اللينة (`ى`):** Never drop the two dots on final `ي` in `ي`-ending words (`المتبقي`، `التالي`، `الحالي`، `اليومي`، `التلقائي`، `الافتراضي`، `الهجري`، `الميلادي`، `العربي`، `الصوتي`، `الذي`، `التي`، `في`، `الباقي`، `الماضي`، `الشهري`، `الأسبوعي`، `السنوي`، `الفوري`، `اليدوي`، `المحلي`، `الرئيسي`، `الأساسي`، `الإضافي`، `النهائي`).
- Use Arabic punctuation in Arabic prose: ، ؟ ؛. Preserve URLs, file paths, technical tokens and format placeholders. Use one space between words; no stray double spaces.
- Prefer natural UI wording: الهاتف، جهات الاتصال as standalone labels; use للهاتف or لجهات الاتصال only where grammatically required by a complete phrase. Avoid truncated prefixes and literal machine translations. Use أداة مصغّرة for widget and المظهر for theme.
- Use Arabic-Indic numerals in Arabic UI prose, preserving technical identifiers such as 4K, PNG and file names. Respect RTL and retain logical placeholder order using explicit indices.
- Keep English and Arabic resource keys and argument indices/types/counts in parity. Preserve nontranslatable technical values. For Android plurals, provide zero, one, two, few, many and other in Arabic; use grammatical forms appropriate to each quantity (صفر ملفات، ملف واحد، ملفان، ثلاثة ملفات، أحد عشر ملفًا). Do not force English plural categories onto Arabic. Preserve the argument contract across localized forms.

## Validation

Run `./gradlew :sahl-theme:testDebugUnitTest`. ArabicStringsQualityTest checks both modules. Automated checks detect common errors, not all grammatical or semantic issues; review every new translation in context before merging.
