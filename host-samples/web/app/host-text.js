// The host page's own texts. The OSOS elements get their Arabic texts from /i18n/ar-OM.json (see boot.js).
const TEXTS = {
  en: {
    title: 'OSOS Dashboard host sample', user: 'User', module: 'Module',
    language: 'العربية', theme: 'Host theme', themeOff: 'OSOS theme',
    hub: 'Insight Hub', config: 'Dashboard Configuration',
    dashboards: 'Dashboard', datasets: 'Dataset', hierarchies: 'Hierarchy', filters: 'Filtering',
    connections: 'Data Sources', access: 'Dashboard Access',
    search: 'Search by name', loading: 'Loading...', noRows: 'No rows yet.', rows: 'row(s)', page: 'page',
    delete: 'Delete', deleted: 'Deleted', yesDelete: 'Yes, delete', cancel: 'Cancel', back: 'Back',
    view: 'View', edit: 'Edit',
    addDashboard: 'Add Dashboard', addDataset: 'Add Dataset', addFilter: 'Add Filter', addHierarchy: 'Add Hierarchy', addDataSource: 'Add data source',
    onlyWays12: 'This page uses the OSOS Dashboard service. Way 3 is the JSON sample: open the Insight Hub.',
    noDashboards: 'No published dashboards you can see in this module.',
  },
  ar: {
    title: 'نموذج مضيف لوحات معلومات OSOS', user: 'المستخدم', module: 'الوحدة',
    language: 'English', theme: 'سمة المضيف', themeOff: 'سمة OSOS',
    hub: 'مركز الرؤى', config: 'إعدادات لوحات المعلومات',
    dashboards: 'لوحة المعلومات', datasets: 'مجموعة البيانات', hierarchies: 'التسلسل الهرمي', filters: 'التصفية',
    connections: 'مصادر البيانات', access: 'صلاحيات لوحات المعلومات',
    search: 'البحث بالاسم', loading: 'جارٍ التحميل...', noRows: 'لا توجد سجلات بعد.', rows: 'سجل', page: 'صفحة',
    delete: 'حذف', deleted: 'تم حذف', yesDelete: 'نعم، احذف', cancel: 'إلغاء', back: 'رجوع',
    view: 'عرض', edit: 'تعديل',
    addDashboard: 'إضافة لوحة معلومات', addDataset: 'إضافة مجموعة بيانات', addFilter: 'إضافة عامل تصفية', addHierarchy: 'إضافة تسلسل هرمي', addDataSource: 'إضافة مصدر بيانات',
    onlyWays12: 'تستخدم هذه الصفحة خدمة لوحات معلومات OSOS. الطريقة 3 هي نموذج JSON: افتح مركز الرؤى.',
    noDashboards: 'لا توجد لوحات معلومات منشورة متاحة لك في هذه الوحدة.',
  },
};

const language = document.documentElement.dir === 'rtl' ? 'ar' : 'en';

export function text(key) {
  return TEXTS[language][key] ?? TEXTS.en[key] ?? key;
}
