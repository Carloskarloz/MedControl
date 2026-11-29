"use client";

import { useEffect, useMemo, useState } from "react";
import type { FormEvent } from "react";
import {
  ArrowDownLeft, ArrowDownToLine, ArrowLeftRight, ArrowRight, ArrowUpRight, Plus,
  Bell, BookOpen, Building2, Check, CheckCheck, CircleHelp, Clock3, Pencil, Trash2, X,
  LayoutDashboard, LogOut, Search, Settings2, WalletCards,
} from "lucide-react";
import ReconciliationWorkspace from "./components/reconciliation-workspace";

type Status = "matched" | "pending" | "review";
type AccessRole = "ADMIN" | "ANALYST" | "VIEWER";
type ApiUser = {
  id: string; email: string; name: string; organizationId: string; organizationName: string; role: AccessRole;
};
type SessionUser = ApiUser & { initials: string; roleLabel: string };
type LoginOrganization = { id: string; name: string };
type AuthApiResponse = {
  user?: ApiUser;
  organizations?: LoginOrganization[];
  error?: { code?: string; message?: string };
};
type Transaction = {
  id: number; date: string; daysAgo: number; name: string; detail: string; initials: string;
  color: string; amount: number; status: Status; category: string;
};
type SaleEditForm = { date: string; name: string; detail: string; amount: string };

const initialTransactions: Omit<Transaction, "date">[] = [
  { id: 1, daysAgo: 0, name: "Nómina del mes", detail: "NÓMINAS ACME LTDA. · 883104", initials: "NA", color: "mint", amount: 4850000, status: "matched", category: "Personal" },
  { id: 2, daysAgo: 0, name: "Stripe · liquidación", detail: "STRIPE PAYMENTS · ST-92381", initials: "S", color: "lilac", amount: 2184600, status: "matched", category: "Ventas" },
  { id: 3, daysAgo: 1, name: "Arriendo oficina", detail: "INMOBILIARIA NORTE · 004817", initials: "IN", color: "peach", amount: -1280000, status: "pending", category: "Arriendo" },
  { id: 4, daysAgo: 1, name: "Google Workspace", detail: "GOOGLE IRELAND · G-774109", initials: "G", color: "sky", amount: -48400, status: "review", category: "Software" },
  { id: 5, daysAgo: 2, name: "Transferencia recibida", detail: "ESTUDIO LUMEN LTDA. · TR-008821", initials: "EL", color: "yellow", amount: 960000, status: "matched", category: "Ventas" },
  { id: 6, daysAgo: 2, name: "Enel", detail: "ENEL CLIENTES · REC-58021", initials: "E", color: "mint", amount: -186320, status: "pending", category: "Suministros" },
  { id: 7, daysAgo: 3, name: "Amazon Business", detail: "AMAZON EU SARL · 407-29183", initials: "a", color: "peach", amount: -73950, status: "matched", category: "Material" },
  { id: 8, daysAgo: 3, name: "Comisión transferencia", detail: "BANCO DE CHILE · COM-00047", initials: "BC", color: "sky", amount: -3500, status: "review", category: "Comisiones" },
];

const statusLabel: Record<Status, string> = { matched: "Conciliado", pending: "Sin conciliar", review: "Revisar" };
const formatAmount = (amount: number) => new Intl.NumberFormat("es-CL", {
  style: "currency", currency: "CLP", maximumFractionDigits: 0,
}).format(Math.abs(amount));
const transactionDirection = (amount: number) => amount > 0 ? "Ingreso" : "Egreso";
const chileDatePartsFormatter = new Intl.DateTimeFormat("en-CA", {
  timeZone: "America/Santiago", year: "numeric", month: "numeric", day: "numeric",
});
const chileShortDateFormatter = new Intl.DateTimeFormat("es-CL", {
  timeZone: "America/Santiago", day: "numeric", month: "short", year: "numeric",
});
const chileMonthYearFormatter = new Intl.DateTimeFormat("es-CL", {
  timeZone: "America/Santiago", month: "long", year: "numeric",
});
const chileMonthFormatter = new Intl.DateTimeFormat("es-CL", {
  timeZone: "America/Santiago", month: "long",
});
const chileTimeFormatter = new Intl.DateTimeFormat("es-CL", {
  timeZone: "America/Santiago", hour: "2-digit", minute: "2-digit", hourCycle: "h23",
});

function getChileDateParts(now: Date) {
  const dateParts = chileDatePartsFormatter.formatToParts(now);
  return {
    year: Number(dateParts.find((part) => part.type === "year")?.value),
    month: Number(dateParts.find((part) => part.type === "month")?.value),
    day: Number(dateParts.find((part) => part.type === "day")?.value),
  };
}

function getTransactionCalendarDate(now: Date, daysAgo: number) {
  const { year, month, day } = getChileDateParts(now);
  return new Date(Date.UTC(year, month - 1, day - daysAgo, 12));
}

function formatTransactionDate(now: Date, daysAgo: number) {
  const date = getTransactionCalendarDate(now, daysAgo);
  return chileShortDateFormatter.format(date).replaceAll(".", "");
}
const helpArticles = [
  { id: "reconcile", title: "Conciliar movimientos", description: "Compara la cartola con los registros contables y envía coincidencias a revisión.", steps: ["Abre Conciliación desde el menú lateral.", "Vincula un movimiento de cada fuente y revisa montos, fechas y referencias.", "Un administrador debe aprobar la propuesta para cerrar la conciliación."], action: "Ir a conciliación" },
  { id: "import", title: "Importar movimientos", description: "Carga la cartola bancaria y los registros contables por separado.", steps: ["Abre Conciliación.", "Importa la cartola bancaria en formato CSV.", "Importa los registros contables como un segundo CSV y revisa las propuestas."], action: "Ir a conciliación" },
  { id: "difference", title: "Revisar diferencias", description: "Entiende por qué la cartola puede diferir de los registros contables.", steps: ["Busca movimientos sin vínculo en cualquiera de las dos fuentes.", "Comprueba comisiones, fechas, referencias e importes.", "Propón una coincidencia para que el responsable la revise y apruebe."], action: "Ir a conciliación" },
  { id: "account", title: "Consultar la cuenta", description: "Revisa el saldo y el estado de sincronización bancaria.", steps: ["Abre Cuentas desde el menú lateral.", "Consulta la cuenta conectada y su última sincronización."], action: "Ver cuenta" },
];

const roleLabels: Record<AccessRole, string> = {
  ADMIN: "Administradora",
  ANALYST: "Analista",
  VIEWER: "Solo lectura",
};
const apiBaseUrl = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:3001/api/v1").replace(/\/$/, "");
const rolePreviewEnabled = process.env.NODE_ENV === "development";
const previewUsers: ApiUser[] = [
  { id: "preview-admin", email: "admin@conb.local", name: "María García", organizationId: "preview-org", organizationName: "ConB · Vista previa", role: "ADMIN" },
  { id: "preview-analyst", email: "analista@conb.local", name: "Camila Rojas", organizationId: "preview-org", organizationName: "ConB · Vista previa", role: "ANALYST" },
  { id: "preview-viewer", email: "consulta@conb.local", name: "Diego Soto", organizationId: "preview-org", organizationName: "ConB · Vista previa", role: "VIEWER" },
];

const rolePermissions: Record<AccessRole, {
  manageAccounts: boolean;
  manageSettings: boolean;
  manageBooks: boolean;
  importMovements: boolean;
  reconcile: boolean;
  exportData: boolean;
}> = {
  ADMIN: { manageAccounts: true, manageSettings: true, manageBooks: true, importMovements: false, reconcile: false, exportData: true },
  ANALYST: { manageAccounts: false, manageSettings: false, manageBooks: true, importMovements: true, reconcile: true, exportData: true },
  VIEWER: { manageAccounts: false, manageSettings: false, manageBooks: false, importMovements: false, reconcile: false, exportData: false },
};

function toSessionUser(user: ApiUser): SessionUser {
  const initials = user.name.split(/\s+/).slice(0, 2).map((part) => part[0] ?? "").join("").toUpperCase();
  return { ...user, initials, roleLabel: roleLabels[user.role] };
}

function LoginScreen({ onLogin, onPreview, loading, error, organizations, previewEnabled }: {
  onLogin: (email: string, password: string, organizationId?: string) => Promise<void>;
  onPreview: (user: ApiUser) => void;
  loading: boolean;
  error: string;
  organizations: LoginOrganization[];
  previewEnabled: boolean;
}) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [organizationId, setOrganizationId] = useState("");

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    void onLogin(email.trim(), password, organizationId || organizations[0]?.id);
  }

  return (
    <main className="login-shell">
      <section className="login-aside">
        <a className="login-brand" href="#inicio" aria-label="ConB">
          <span className="brand-mark"><ArrowLeftRight size={18} strokeWidth={2.4} /></span>
          <span>Con<span className="brand-period">B</span></span>
        </a>
        <div className="login-aside-copy">
          <span className="login-kicker">CONCILIACIÓN BANCARIA</span>
          <h1>Las cuentas claras empiezan aquí.</h1>
          <p>Un espacio para revisar, ordenar y conciliar los movimientos de tu negocio.</p>
        </div>
        <span className="login-aside-footer">CONB · FINANZAS PARA NEGOCIOS</span>
      </section>
      <section className="login-main">
        <div className="login-card">
          <span className="login-eyebrow"><span /> ACCESO A CONB</span>
          <h2>Inicia sesión</h2>
          <p className="login-description">Ingresa con la cuenta asignada a tu empresa.</p>
          <form className="login-form" onSubmit={submit}>
            <label className="login-field"><span>Correo electrónico</span><input type="email" name="email" autoComplete="username" required value={email} onChange={(event) => setEmail(event.target.value)} /></label>
            <label className="login-field"><span>Contraseña</span><input type="password" name="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} /></label>
            {organizations.length > 1 && <label className="login-field"><span>Empresa</span><select value={organizationId || organizations[0].id} onChange={(event) => setOrganizationId(event.target.value)}>{organizations.map((organization) => <option key={organization.id} value={organization.id}>{organization.name}</option>)}</select></label>}
            {error && <p className="login-error" role="alert">{error}</p>}
            <button className="button-primary login-submit" type="submit" disabled={loading}>{loading ? "Validando…" : "Iniciar sesión"}<ArrowRight size={15} /></button>
          </form>
          {previewEnabled && <section className="login-preview" aria-label="Perfiles de vista previa">
            <div className="login-preview-heading"><strong>Vista previa local</strong><small>Solo desarrollo · no autentica ni conecta con la API</small></div>
            {previewUsers.map((user) => <button className="login-preview-option" type="button" key={user.role} onClick={() => onPreview(user)}><span><strong>{roleLabels[user.role]}</strong><small>{user.name}</small></span><ArrowRight size={15} /></button>)}
          </section>}
        </div>
      </section>
    </main>
  );
}

export default function Home() {
  const [sessionUser, setSessionUser] = useState<SessionUser | null>(null);
  const [previewSession, setPreviewSession] = useState(false);
  const [authLoading, setAuthLoading] = useState<boolean>(true);
  const [loginSubmitting, setLoginSubmitting] = useState(false);
  const [authError, setAuthError] = useState("");
  const [loginOrganizations, setLoginOrganizations] = useState<LoginOrganization[]>([]);
  const [now, setNow] = useState(() => new Date());
  const [transactions, setTransactions] = useState<Transaction[]>(() => initialTransactions.map((transaction) => ({
    ...transaction,
    date: formatTransactionDate(new Date(), transaction.daysAgo),
  })));
  const [filter, setFilter] = useState<"all" | Status>("all");
  const [query, setQuery] = useState("");
  const initialBookPeriod = getChileDateParts(new Date());
  const [bookYear, setBookYear] = useState(initialBookPeriod.year);
  const [bookMonth, setBookMonth] = useState(initialBookPeriod.month);
  const [editingSaleId, setEditingSaleId] = useState<number | null>(null);
  const [saleEditForm, setSaleEditForm] = useState<SaleEditForm | null>(null);
  const [newSaleForm, setNewSaleForm] = useState<SaleEditForm | null>(null);
  const [activeNav, setActiveNav] = useState("Conciliación");
  const [notice, setNotice] = useState("");
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [notificationsRead, setNotificationsRead] = useState(false);
  const [helpOpen, setHelpOpen] = useState(false);
  const [helpArticleId, setHelpArticleId] = useState<string | null>(null);
  const [notifyPending, setNotifyPending] = useState(true);
  const [suggestMatches, setSuggestMatches] = useState(true);
  const permissions = sessionUser ? rolePermissions[sessionUser.role] : null;
  const canManageAccounts = permissions?.manageAccounts ?? false;
  const canManageSettings = permissions?.manageSettings ?? false;
  const canManageBooks = permissions?.manageBooks ?? false;
  const canImport = permissions?.importMovements ?? false;
  const canReconcile = permissions?.reconcile ?? false;
  const canExport = permissions?.exportData ?? false;

  useEffect(() => {
    let cancelled = false;
    async function restoreSession() {
      try {
        let response = await fetch(`${apiBaseUrl}/auth/me`, { credentials: "include", cache: "no-store" });
        if (response.status === 401) {
          const refreshResponse = await fetch(`${apiBaseUrl}/auth/refresh`, { method: "POST", credentials: "include", cache: "no-store" });
          if (refreshResponse.status === 401) return;
          if (!refreshResponse.ok) throw new Error("No se pudo renovar la sesión.");
          response = await fetch(`${apiBaseUrl}/auth/me`, { credentials: "include", cache: "no-store" });
        }
        if (response.status === 401) return;
        if (!response.ok) throw new Error("No se pudo validar la sesión.");
        const data = await response.json() as AuthApiResponse;
        if (!data.user) throw new Error("La API devolvió una sesión no válida.");
        if (!cancelled) {
          const user = toSessionUser(data.user);
          setSessionUser(user);
          setPreviewSession(false);
          setActiveNav(user.role === "ADMIN" ? "Ajustes" : user.role === "ANALYST" ? "Conciliación" : "Resumen");
        }
      } catch {
        if (!cancelled) setAuthError("No se pudo conectar con el servicio de autenticación.");
      } finally {
        if (!cancelled) setAuthLoading(false);
      }
    }
    void restoreSession();
    return () => { cancelled = true; };
  }, []);

  useEffect(() => {
    const intervalId = window.setInterval(() => {
      const currentDate = new Date();
      setNow(currentDate);
      setTransactions((current) => current.map((transaction) => ({
        ...transaction,
        date: formatTransactionDate(currentDate, transaction.daysAgo),
      })));
    }, 60_000);
    return () => window.clearInterval(intervalId);
  }, []);

  const visibleTransactions = useMemo(() => {
    const normalizedQuery = query.trim().toLocaleLowerCase("es");
    return transactions.filter((transaction) => {
      const matchesFilter = filter === "all" || transaction.status === filter;
      const matchesQuery = `${transaction.name} ${transaction.detail} ${transaction.category}`
        .toLocaleLowerCase("es").includes(normalizedQuery);
      return matchesFilter && matchesQuery;
    });
  }, [filter, query, transactions]);
  const matchedCount = transactions.filter((transaction) => transaction.status === "matched").length;
  const openCount = transactions.length - matchedCount;
  const notifications = transactions.filter((transaction) => transaction.status !== "matched");
  const categoryTotals = Array.from(new Set(transactions.map((transaction) => transaction.category))).map((category) => {
    const entries = transactions.filter((transaction) => transaction.category === category);
    return {
      category,
      count: entries.length,
      total: entries.reduce((sum, transaction) => sum + transaction.amount, 0),
      matched: entries.filter((transaction) => transaction.status === "matched").length,
    };
  });
  const largestCategory = Math.max(...categoryTotals.map((category) => Math.abs(category.total)), 1);
  const currentMonthName = chileMonthFormatter.format(now);
  const currentMonthYear = chileMonthYearFormatter.format(now);
  const currentMonthYearUpper = currentMonthYear.toLocaleUpperCase("es-CL");
  const currentTime = chileTimeFormatter.format(now);
  const currentBookYear = getChileDateParts(now).year;
  const bookMonthYear = chileMonthYearFormatter.format(new Date(Date.UTC(bookYear, bookMonth - 1, 15, 12)));
  const bookYears = Array.from({ length: 6 }, (_, index) => currentBookYear - index);
  const monthOptions = Array.from({ length: 12 }, (_, index) => ({
    value: index + 1,
    label: chileMonthFormatter.format(new Date(Date.UTC(2024, index, 15, 12))),
  }));
  const monthlyBookEntries = useMemo(() => transactions.flatMap((transaction) => {
    const date = getTransactionCalendarDate(now, transaction.daysAgo);
    if (date.getUTCFullYear() !== bookYear || date.getUTCMonth() + 1 !== bookMonth) return [];
    const type = transaction.amount < 0 ? "purchase" : transaction.category === "Ventas" ? "sale" : null;
    return type ? [{ ...transaction, bookType: type, bookDate: date }] : [];
  }), [bookMonth, bookYear, now, transactions]);
  const monthlyPurchases = monthlyBookEntries.filter((entry) => entry.bookType === "purchase");
  const monthlySales = monthlyBookEntries.filter((entry) => entry.bookType === "sale");
  const purchaseTotal = monthlyPurchases.reduce((sum, entry) => sum + Math.abs(entry.amount), 0);
  const salesTotal = monthlySales.reduce((sum, entry) => sum + entry.amount, 0);
  const activeHelpArticle = helpArticles.find((article) => article.id === helpArticleId);

  function exportCsv() {
    const rows = [
      ["Fecha", "Movimiento", "Referencia", "Categoría", "Tipo", "Importe CLP", "Estado"],
      ...visibleTransactions.map((transaction) => [transaction.date, transaction.name, transaction.detail,
        transaction.category, transactionDirection(transaction.amount), transaction.amount.toFixed(0), statusLabel[transaction.status]]),
    ];
    const csv = rows.map((row) => row.map((cell) => `"${cell.replaceAll('"', '""')}"`).join(";")).join("\n");
    const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = `conciliacion-${currentMonthYear.toLocaleLowerCase("es-CL").replaceAll(" ", "-")}.csv`;
    link.click();
    URL.revokeObjectURL(url);
    setNotice("Extracto exportado en formato CSV");
  }

  function startEditingSale(entry: Transaction) {
    if (entry.status === "matched" || !canManageBooks) return;
    const date = getTransactionCalendarDate(now, entry.daysAgo).toISOString().slice(0, 10);
    setEditingSaleId(entry.id);
    setSaleEditForm({ date, name: entry.name, detail: entry.detail, amount: String(entry.amount) });
  }

  function cancelEditingSale() {
    setEditingSaleId(null);
    setSaleEditForm(null);
  }

  function saveSale(entry: Transaction) {
    if (entry.status === "matched" || !canManageBooks || !saleEditForm) return;
    const name = saleEditForm.name.trim();
    const detail = saleEditForm.detail.trim();
    const amount = Number(saleEditForm.amount);
    const selectedDate = new Date(`${saleEditForm.date}T12:00:00.000Z`);
    if (!name || !detail || !saleEditForm.date || !Number.isFinite(selectedDate.getTime())
      || selectedDate.toISOString().slice(0, 10) !== saleEditForm.date || !Number.isFinite(amount) || amount <= 0) {
      setNotice("Revisa la fecha, el cliente, el detalle y el monto de la venta.");
      return;
    }

    const today = getTransactionCalendarDate(now, 0);
    const daysAgo = Math.round((today.getTime() - selectedDate.getTime()) / (24 * 60 * 60 * 1000));
    setTransactions((current) => current.map((transaction) => transaction.id === entry.id
      ? { ...transaction, date: formatTransactionDate(now, daysAgo), daysAgo, name, detail, amount }
      : transaction));
    cancelEditingSale();
    setNotice("Venta actualizada.");
  }

  function deleteSale(entry: Transaction) {
    if (entry.status === "matched" || !canManageBooks) return;
    const confirmed = window.confirm(`¿Eliminar la venta "${entry.name}"? Esta acción no se puede deshacer.`);
    if (!confirmed) return;
    setTransactions((current) => current.filter((transaction) => transaction.id !== entry.id));
    if (editingSaleId === entry.id) cancelEditingSale();
    setNotice("Venta eliminada.");
  }

  function startCreatingSale() {
    if (!canManageBooks) return;
    const date = getTransactionCalendarDate(now, 0).toISOString().slice(0, 10);
    setEditingSaleId(null);
    setSaleEditForm(null);
    setNewSaleForm({ date, name: "", detail: "", amount: "" });
  }

  function createSale(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!canManageBooks || !newSaleForm) return;
    const name = newSaleForm.name.trim();
    const detail = newSaleForm.detail.trim();
    const amount = Number(newSaleForm.amount);
    const selectedDate = new Date(`${newSaleForm.date}T12:00:00.000Z`);
    if (!name || !detail || !newSaleForm.date || !Number.isFinite(selectedDate.getTime())
      || selectedDate.toISOString().slice(0, 10) !== newSaleForm.date || !Number.isFinite(amount) || amount <= 0) {
      setNotice("Completa una fecha válida, cliente, detalle y monto mayor a cero.");
      return;
    }

    const today = getTransactionCalendarDate(now, 0);
    const daysAgo = Math.round((today.getTime() - selectedDate.getTime()) / (24 * 60 * 60 * 1000));
    const initials = name.split(/\s+/).slice(0, 2).map((part) => part[0] ?? "").join("").toUpperCase();
    const id = transactions.reduce((highestId, transaction) => Math.max(highestId, transaction.id), 0) + 1;
    setTransactions((current) => [...current, {
      id,
      date: formatTransactionDate(now, daysAgo),
      daysAgo,
      name,
      detail,
      initials,
      color: "mint",
      amount,
      status: "pending",
      category: "Ventas",
    }]);
    setBookYear(selectedDate.getUTCFullYear());
    setBookMonth(selectedDate.getUTCMonth() + 1);
    setNewSaleForm(null);
    setNotice("Venta creada; queda pendiente de conciliación.");
  }

  async function login(email: string, password: string, organizationId?: string) {
    setLoginSubmitting(true);
    setAuthError("");
    try {
      const response = await fetch(`${apiBaseUrl}/auth/login`, {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email, password, ...(organizationId ? { organizationId } : {}) }),
      });
      const data = await response.json() as AuthApiResponse;
      if (response.status === 409 && data.organizations?.length) {
        setLoginOrganizations(data.organizations);
        setAuthError(data.error?.message ?? "Selecciona una empresa para continuar.");
        return;
      }
      if (!response.ok || !data.user) throw new Error(data.error?.message ?? "No se pudo iniciar sesión.");
      const user = toSessionUser(data.user);
      setSessionUser(user);
      setPreviewSession(false);
      setLoginOrganizations([]);
      setActiveNav(user.role === "ADMIN" ? "Ajustes" : user.role === "ANALYST" ? "Conciliación" : "Resumen");
    } catch (error) {
      setAuthError(error instanceof Error ? error.message : "No se pudo conectar con el servicio de autenticación.");
    } finally {
      setLoginSubmitting(false);
    }
  }

  async function logout() {
    try {
      await fetch(`${apiBaseUrl}/auth/logout`, { method: "POST", credentials: "include" });
    } catch {
      // Clear the local view even if the API is temporarily unavailable.
    }
    setSessionUser(null);
      setPreviewSession(false);
    setActiveNav("Conciliación");
  }

  function renderSecondaryView() {
    const descriptions: Record<string, string> = {
      Resumen: "El estado de tus finanzas, de un vistazo.",
      Movimientos: "Consulta y gestiona todos los movimientos de la cuenta.",
      Cuentas: "Saldos y conexiones bancarias de tu negocio.",
      "Compras y ventas": "Libros operativos separados por mes y año.",
      Informes: "Una lectura clara de la actividad de este periodo.",
      Ajustes: "Preferencias de conciliación y notificaciones.",
    };

    return (
      <>
        <section className="page-heading section-page-heading">
          <div><div className="eyebrow"><span className="eyebrow-line" /> FINANZAS · {activeNav === "Compras y ventas" ? bookMonthYear.toLocaleUpperCase("es-CL") : currentMonthYearUpper}</div><h1>{activeNav}</h1><p className="heading-copy">{descriptions[activeNav]}</p></div>
          {(activeNav === "Movimientos" || activeNav === "Informes") && canExport && <button className="button-secondary" onClick={exportCsv}><ArrowDownToLine size={16} /> Exportar CSV</button>}
        </section>

        {activeNav === "Compras y ventas" && (
          <>
            <section className="book-period-toolbar" aria-label="Período de los libros">
              <p>Selecciona un período para mantener los registros mensuales separados.</p>
              <div className="book-period-fields">
                <label><span>Año</span><select aria-label="Año del libro" value={bookYear} onChange={(event) => setBookYear(Number(event.target.value))}>{bookYears.map((year) => <option key={year} value={year}>{year}</option>)}</select></label>
                <label><span>Mes</span><select aria-label="Mes del libro" value={bookMonth} onChange={(event) => setBookMonth(Number(event.target.value))}>{monthOptions.map((month) => <option key={month.value} value={month.value}>{month.label}</option>)}</select></label>
              </div>
            </section>
            <section className="summary-grid book-summary-grid" aria-label="Totales del período">
              <article className="summary-card"><div className="summary-top"><span>Compras operativas</span><span>{monthlyPurchases.length} {monthlyPurchases.length === 1 ? "movimiento" : "movimientos"}</span></div><strong className="summary-value">{formatAmount(purchaseTotal)}</strong><div className="summary-foot"><span>{bookMonthYear}</span></div></article>
              <article className="summary-card"><div className="summary-top"><span>Ventas registradas</span><span>{monthlySales.length} {monthlySales.length === 1 ? "movimiento" : "movimientos"}</span></div><strong className="summary-value">{formatAmount(salesTotal)}</strong><div className="summary-foot"><span>{bookMonthYear}</span></div></article>
              <article className="summary-card difference-card"><div className="summary-top"><span>Balance operativo</span><span className="difference-dot" /></div><strong className="summary-value">{salesTotal - purchaseTotal < 0 ? "−" : "+"}{formatAmount(salesTotal - purchaseTotal)}</strong><div className="summary-foot"><span>Ventas menos compras</span></div></article>
            </section>
            <div className="book-columns">
              <section className="workspace-panel book-panel">
                <div className="section-heading"><div><h2>Libro de compras</h2><p>{monthlyPurchases.length} {monthlyPurchases.length === 1 ? "movimiento de salida" : "movimientos de salida"} en el período.</p></div></div>
                <div className="table-scroll"><table className="transactions-table"><thead><tr><th>FECHA</th><th>PROVEEDOR / MOVIMIENTO</th><th>CATEGORÍA</th><th>TIPO</th><th>MONTO</th></tr></thead><tbody>
                  {monthlyPurchases.map((entry) => <tr key={entry.id}><td className="date-cell">{entry.date}</td><td><div className="transaction-copy"><strong>{entry.name}</strong><small>{entry.detail}</small></div></td><td><span className="category-label">{entry.category}</span></td><td><span className="direction-pill expense">Egreso</span></td><td className="amount-cell">−{formatAmount(entry.amount)}</td></tr>)}
                  {monthlyPurchases.length === 0 && <tr><td className="empty-state" colSpan={5}>No hay compras operativas en este período.</td></tr>}
                </tbody></table></div>
              </section>
              <section className="workspace-panel book-panel">
                <div className="section-heading"><div><h2>Libro de ventas</h2><p>{monthlySales.length} {monthlySales.length === 1 ? "movimiento de ingreso" : "movimientos de ingreso"} clasificados como ventas.</p></div>{canManageBooks && <button className="button-primary sale-create-button" type="button" onClick={startCreatingSale}><Plus size={14} />Nueva venta</button>}</div>
                {newSaleForm && (
                  <form className="sale-create-form" onSubmit={createSale}>
                    <label className="sale-create-field"><span>Fecha</span><input type="date" required value={newSaleForm.date} onChange={(event) => setNewSaleForm({ ...newSaleForm, date: event.target.value })} /></label>
                    <label className="sale-create-field"><span>Cliente / movimiento</span><input required value={newSaleForm.name} onChange={(event) => setNewSaleForm({ ...newSaleForm, name: event.target.value })} /></label>
                    <label className="sale-create-field"><span>Detalle / referencia</span><input required value={newSaleForm.detail} onChange={(event) => setNewSaleForm({ ...newSaleForm, detail: event.target.value })} /></label>
                    <label className="sale-create-field"><span>Monto (CLP)</span><input type="number" min="1" step="1" required value={newSaleForm.amount} onChange={(event) => setNewSaleForm({ ...newSaleForm, amount: event.target.value })} /></label>
                    <div className="sale-create-actions"><button className="button-primary" type="submit">Guardar venta</button><button className="button-secondary" type="button" onClick={() => setNewSaleForm(null)}>Cancelar</button></div>
                  </form>
                )}
                <div className="table-scroll"><table className="transactions-table"><thead><tr><th>FECHA</th><th>CLIENTE / MOVIMIENTO</th><th>CATEGORÍA</th><th>TIPO</th><th>MONTO</th><th>ACCIONES</th></tr></thead><tbody>
                  {monthlySales.map((entry) => {
                    const isEditing = editingSaleId === entry.id && saleEditForm !== null;
                    const isLocked = entry.status === "matched" || !canManageBooks;
                    return <tr key={entry.id}>
                      {isEditing && saleEditForm ? (
                        <>
                          <td><input className="sale-edit-field" type="date" aria-label="Fecha de venta" value={saleEditForm.date} onChange={(event) => setSaleEditForm({ ...saleEditForm, date: event.target.value })} /></td>
                          <td><div className="sale-edit-copy"><input className="sale-edit-field" aria-label="Cliente o movimiento" value={saleEditForm.name} onChange={(event) => setSaleEditForm({ ...saleEditForm, name: event.target.value })} /><input className="sale-edit-field sale-edit-detail" aria-label="Detalle o referencia" value={saleEditForm.detail} onChange={(event) => setSaleEditForm({ ...saleEditForm, detail: event.target.value })} /></div></td>
                          <td><span className="category-label">{entry.category}</span></td>
                          <td><span className="direction-pill income">Ingreso</span></td>
                          <td><input className="sale-edit-field sale-edit-amount" type="number" min="1" step="1" aria-label="Monto de venta" value={saleEditForm.amount} onChange={(event) => setSaleEditForm({ ...saleEditForm, amount: event.target.value })} /></td>
                          <td><div className="sale-actions"><button className="sale-action-button" type="button" onClick={() => saveSale(entry)}><Check size={13} />Guardar</button><button className="sale-action-button" type="button" onClick={cancelEditingSale}><X size={13} />Cancelar</button></div></td>
                        </>
                      ) : (
                        <>
                          <td className="date-cell">{entry.date}</td>
                          <td><div className="transaction-copy"><strong>{entry.name}</strong><small>{entry.detail}</small></div></td>
                          <td><span className="category-label">{entry.category}</span></td>
                          <td><span className="direction-pill income">Ingreso</span></td>
                          <td className="amount-cell credit">+{formatAmount(entry.amount)}</td>
                          <td><div className="sale-actions"><button className="sale-action-button" type="button" disabled={isLocked} title={isLocked ? (entry.status === "matched" ? "No se puede editar una venta conciliada." : "Tu rol no permite editar ventas.") : "Editar venta"} onClick={() => startEditingSale(entry)}><Pencil size={13} />Editar</button><button className="sale-action-button delete" type="button" disabled={isLocked} title={isLocked ? (entry.status === "matched" ? "No se puede eliminar una venta conciliada." : "Tu rol no permite eliminar ventas.") : "Eliminar venta"} onClick={() => deleteSale(entry)}><Trash2 size={13} />Eliminar</button>{isLocked && <small className="sale-lock-note">{entry.status === "matched" ? "Conciliada" : "Solo lectura"}</small>}</div></td>
                        </>
                      )}
                    </tr>;
                  })}
                  {monthlySales.length === 0 && <tr><td className="empty-state" colSpan={6}>No hay ventas registradas en este período.</td></tr>}
                </tbody></table></div>
              </section>
            </div>
            <p className="book-disclaimer">Registro operativo basado en movimientos de demostración. No reemplaza los libros tributarios; para ello se requieren facturas/DTE y el desglose de IVA.</p>
          </>
        )}

        {activeNav === "Resumen" && (
          <>
            <section className="summary-grid" aria-label="Resumen financiero">
              <article className="summary-card"><div className="summary-top"><span>Saldo disponible</span><span className="summary-icon bank-icon"><Building2 size={16} /></span></div><strong className="summary-value">$18.420.800 <small>CLP</small></strong><div className="summary-foot"><span>Banco de Chile · ···· 4821</span></div></article>
              <article className="summary-card"><div className="summary-top"><span>Movimientos del mes</span><span className="summary-icon ledger-icon"><WalletCards size={16} /></span></div><strong className="summary-value">{transactions.length}</strong><div className="summary-foot"><span>Actividad registrada en {currentMonthName}</span></div></article>
              <article className="summary-card difference-card"><div className="summary-top"><span>Por atender</span><span className="difference-dot" /></div><strong className="summary-value">{openCount}</strong><div className="summary-foot"><span className="difference-foot">Pendientes de conciliación</span></div></article>
              <article className="summary-card progress-card"><div className="summary-top"><span>Conciliación completada</span><span className="summary-icon check-icon"><CheckCheck size={16} /></span></div><strong className="summary-value">{Math.round((matchedCount / transactions.length) * 100)}<small>%</small></strong><div className="progress-track"><span style={{ width: `${(matchedCount / transactions.length) * 100}%` }} /></div><div className="summary-foot"><span>{matchedCount} de {transactions.length} movimientos</span></div></article>
            </section>
            <div className="workspace-columns">
              <section className="workspace-panel">
                <div className="section-heading"><div><h2>Necesitan tu atención</h2><p>Movimientos aún no conciliados.</p></div><button className="view-all-button" onClick={() => setActiveNav("Conciliación")}>Ir a conciliación <ArrowRight size={14} /></button></div>
                <div className="overview-alert-list">
                  {notifications.slice(0, 4).map((transaction) => <button className="overview-alert" key={transaction.id} onClick={() => { setActiveNav("Conciliación"); setFilter(transaction.status); }}>
                    <span className={`notification-symbol ${transaction.status}`}><Clock3 size={14} /></span><span className="overview-alert-copy"><strong>{transaction.name}</strong><small>{transaction.status === "review" ? "Necesita revisión" : "Sin conciliar"} · {transaction.date}</small></span><strong className="overview-alert-amount">{transaction.amount > 0 ? "+" : "−"}{formatAmount(transaction.amount)}</strong><ArrowRight size={14} />
                  </button>)}
                  {notifications.length === 0 && <p className="notification-empty">Todo está conciliado.</p>}
                </div>
              </section>
              <section className="workspace-panel account-overview-panel"><div className="section-heading"><div><h2>Cuenta principal</h2><p>Sincronizada hoy a las {currentTime}.</p></div></div><div className="account-overview"><span className="bank-mark">B</span><div><strong>Banco de Chile</strong><small>Cuenta empresa · ···· 4821</small></div></div><div className="account-overview-balance"><small>Saldo bancario</small><strong>$18.420.800 <span>CLP</span></strong></div><button className="view-all-button" onClick={() => setActiveNav("Cuentas")}>Ver cuenta <ArrowRight size={14} /></button></section>
            </div>
          </>
        )}

        {activeNav === "Movimientos" && (
          <section className="workspace-panel movement-view">
            <div className="table-toolbar movement-toolbar"><div className="section-heading"><div><h2>Todos los movimientos</h2><p>{visibleTransactions.length} registros en el periodo.</p></div></div><label className="search-field"><Search size={15} /><input aria-label="Buscar movimiento" placeholder="Buscar movimiento..." value={query} onChange={(event) => setQuery(event.target.value)} /></label></div>
            <div className="table-scroll"><table className="transactions-table"><thead><tr><th>FECHA</th><th>MOVIMIENTO</th><th>CATEGORÍA</th><th>TIPO</th><th>IMPORTE</th><th>ESTADO</th><th><span className="visually-hidden">Acción</span></th></tr></thead><tbody>
              {visibleTransactions.map((transaction) => <tr key={transaction.id}><td className="date-cell">{transaction.date}</td><td><div className="transaction-name-cell"><span className={`merchant-avatar ${transaction.color}`}>{transaction.initials}</span><span className="transaction-copy"><strong>{transaction.name}</strong><small>{transaction.detail}</small></span></div></td><td><span className="category-label">{transaction.category}</span></td><td><span className={`direction-pill ${transaction.amount > 0 ? "income" : "expense"}`}>{transactionDirection(transaction.amount)}</span></td><td className={`amount-cell ${transaction.amount > 0 ? "credit" : ""}`}>{transaction.amount > 0 ? "+" : "−"}{formatAmount(transaction.amount)}</td><td><span className={`status-pill ${transaction.status}`}><span />{statusLabel[transaction.status]}</span></td><td className="action-cell">{transaction.status !== "matched" ? <button className="row-action" onClick={() => setActiveNav("Conciliación")}>Revisar<ArrowRight size={13} /></button> : <span className="matched-check"><Check size={15} /></span>}</td></tr>)}
              {visibleTransactions.length === 0 && <tr><td className="empty-state" colSpan={7}>No hay movimientos que coincidan con la búsqueda.</td></tr>}
            </tbody></table></div>
          </section>
        )}

        {activeNav === "Cuentas" && (
          <>
            <section className="account-detail-card"><div className="account-detail-top"><div className="account-overview"><span className="bank-mark">B</span><div><strong>Banco de Chile</strong><small>Cuenta corriente empresa · ···· 4821</small></div></div><span className="connected-status"><span /> Conectada</span></div><div className="account-detail-balance"><small>Saldo disponible</small><strong>$18.420.800 <span>CLP</span></strong></div><div className="account-detail-meta"><div><small>TIPO DE CUENTA</small><strong>Cuenta corriente</strong></div><div><small>MONEDA</small><strong>Peso chileno (CLP)</strong></div><div><small>ÚLTIMA SINCRONIZACIÓN</small><strong>Hoy, {currentTime}</strong></div></div>{canManageAccounts && <button className="button-secondary" onClick={() => setNotice("La cuenta ya está sincronizada")}>Actualizar conexión</button>}</section>
            <div className="section-heading account-transactions-heading"><div><h2>Actividad reciente</h2><p>Movimientos asociados a esta cuenta.</p></div><button className="view-all-button" onClick={() => setActiveNav("Movimientos")}>Ver movimientos <ArrowRight size={14} /></button></div>
            <section className="workspace-panel account-recent-list">{transactions.slice(0, 4).map((transaction) => <div className="account-recent-row" key={transaction.id}><span className={`merchant-avatar ${transaction.color}`}>{transaction.initials}</span><span className="transaction-copy"><strong>{transaction.name}</strong><small>{transaction.date}</small></span><strong className={`amount-cell ${transaction.amount > 0 ? "credit" : ""}`}>{transaction.amount > 0 ? "+" : "−"}{formatAmount(transaction.amount)}</strong></div>)}</section>
          </>
        )}

        {activeNav === "Informes" && (
          <>
            <section className="summary-grid report-summary-grid"><article className="summary-card"><div className="summary-top"><span>Ingresos del periodo</span><span className="summary-icon check-icon"><ArrowDownLeft size={16} /></span></div><strong className="summary-value">{formatAmount(transactions.filter((transaction) => transaction.amount > 0).reduce((sum, transaction) => sum + transaction.amount, 0))}</strong><div className="summary-foot"><span>Abonos registrados</span></div></article><article className="summary-card"><div className="summary-top"><span>Gastos del periodo</span><span className="summary-icon ledger-icon"><ArrowUpRight size={16} /></span></div><strong className="summary-value">{formatAmount(transactions.filter((transaction) => transaction.amount < 0).reduce((sum, transaction) => sum + Math.abs(transaction.amount), 0))}</strong><div className="summary-foot"><span>Cargos registrados</span></div></article><article className="summary-card"><div className="summary-top"><span>Balance neto</span><span className="summary-icon bank-icon"><ArrowLeftRight size={16} /></span></div><strong className="summary-value">{formatAmount(transactions.reduce((sum, transaction) => sum + transaction.amount, 0))}</strong><div className="summary-foot"><span>Ingresos menos gastos</span></div></article><article className="summary-card"><div className="summary-top"><span>Conciliados</span><span className="summary-icon check-icon"><CheckCheck size={16} /></span></div><strong className="summary-value">{matchedCount}<small className="count-total"> / {transactions.length}</small></strong><div className="summary-foot"><span>Movimientos revisados</span></div></article></section>
            <section className="workspace-panel report-panel"><div className="section-heading"><div><h2>Detalle por categoría</h2><p>Importe neto de los movimientos del periodo en CLP.</p></div></div><div className="category-report-list">{categoryTotals.map((category) => <div className="category-report-row" key={category.category}><div className="category-report-heading"><strong>{category.category}</strong><span>{category.count} {category.count === 1 ? "movimiento" : "movimientos"}</span><strong>{category.total >= 0 ? "+" : "−"}{formatAmount(category.total)}</strong></div><div className="category-report-track"><span style={{ width: `${Math.max(4, Math.abs(category.total) / largestCategory * 100)}%` }} /></div><small>{category.matched} de {category.count} conciliados</small></div>)}</div></section>
          </>
        )}

        {activeNav === "Ajustes" && (
          <div className="settings-layout"><section className="workspace-panel settings-panel"><div className="section-heading"><div><h2>Conciliación</h2><p>Configura cómo revisar los movimientos.</p></div></div><label className="setting-row"><span><strong>Sugerir coincidencias automáticas</strong><small>Mostrar coincidencias probables al revisar movimientos.</small></span><input type="checkbox" checked={suggestMatches} onChange={(event) => setSuggestMatches(event.target.checked)} /></label><label className="setting-row"><span><strong>Avisos de movimientos pendientes</strong><small>Mostrar una alerta cuando haya movimientos por conciliar.</small></span><input type="checkbox" checked={notifyPending} onChange={(event) => setNotifyPending(event.target.checked)} /></label></section><section className="workspace-panel settings-panel"><div className="section-heading"><div><h2>Preferencias de cuenta</h2><p>Valores usados en este espacio de trabajo.</p></div></div><div className="setting-info-row"><span>Cuenta predeterminada</span><strong>Banco de Chile ···· 4821</strong></div><div className="setting-info-row"><span>Moneda</span><strong>Peso chileno (CLP)</strong></div><div className="setting-info-row"><span>Periodo activo</span><strong>{currentMonthYear}</strong></div></section></div>
        )}
      </>
    );
  }

  if (authLoading) return <main className="auth-loading" role="status">Validando sesión…</main>;

  if (!sessionUser) {
    return <LoginScreen
      onLogin={login}
      onPreview={(user) => {
        const previewUser = toSessionUser(user);
        setSessionUser(previewUser);
        setPreviewSession(true);
        setActiveNav(user.role === "ADMIN" ? "Ajustes" : user.role === "ANALYST" ? "Conciliación" : "Resumen");
      }}
      loading={loginSubmitting}
      error={authError}
      organizations={loginOrganizations}
      previewEnabled={rolePreviewEnabled}
    />;
  }

  return (
    <main className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#inicio" aria-label="ConB, inicio">
          <span className="brand-mark"><ArrowLeftRight size={18} strokeWidth={2.4} /></span>
          <span>Con<span className="brand-period">B</span></span>
        </a>
        <p className="nav-label">ESPACIO DE TRABAJO</p>
        <nav className="primary-nav" aria-label="Navegación principal">
          {[
            { label: "Resumen", icon: LayoutDashboard }, { label: "Conciliación", icon: ArrowLeftRight },
            { label: "Movimientos", icon: WalletCards }, { label: "Cuentas", icon: Building2 },
          ].map(({ label, icon: Icon }) => (
            <button className={`nav-item ${activeNav === label ? "active" : ""}`} key={label} aria-label={label} title={label} onClick={() => { setActiveNav(label); setFilter("all"); setQuery(""); setNotificationsOpen(false); }}>
              <Icon size={17} strokeWidth={1.8} /><span>{label}</span>
              {label === "Conciliación" && <span className="nav-count">{openCount}</span>}
            </button>
          ))}
        </nav>
        <p className="nav-label nav-label-lower">GESTIÓN</p>
        <nav className="primary-nav" aria-label="Gestión">
          <button className={`nav-item ${activeNav === "Informes" ? "active" : ""}`} onClick={() => { setActiveNav("Informes"); setNotificationsOpen(false); }}><ArrowUpRight size={17} /><span>Informes</span></button>
                    <button className={`nav-item ${activeNav === "Compras y ventas" ? "active" : ""}`} onClick={() => { setActiveNav("Compras y ventas"); setNotificationsOpen(false); }}><BookOpen size={17} /><span>Compras y ventas</span></button>
          {canManageSettings && <button className={`nav-item ${activeNav === "Ajustes" ? "active" : ""}`} onClick={() => { setActiveNav("Ajustes"); setNotificationsOpen(false); }}><Settings2 size={17} /><span>Ajustes</span></button>}
        </nav>
        <div className="sidebar-bottom">
          <div className="profile-button"><span className="profile-avatar">{sessionUser.initials}</span>
            <span className="workspace-copy"><strong>{sessionUser.name}</strong><small>{previewSession ? "Vista previa local" : sessionUser.roleLabel}</small></span>
            <button className="profile-logout" aria-label="Cerrar sesión" title="Cerrar sesión" onClick={() => { void logout(); }}><LogOut size={16} /></button>
          </div>
        </div>
      </aside>

      <section className="main-panel">
        <header className="topbar">
          <div className="breadcrumbs"><span>Finanzas</span><span className="crumb-slash">/</span><strong>{activeNav}</strong></div>
          <div className="topbar-actions"><span className="sync-state"><span className="sync-dot" /> Sincronizado hoy, {currentTime}</span>
            <div className="notification-menu">
              <button
                className="icon-button notification-button"
                aria-label={notificationsOpen ? "Cerrar notificaciones" : `Ver notificaciones${notifications.length ? `, ${notifications.length} pendientes` : ""}`}
                aria-expanded={notificationsOpen}
                aria-controls="notification-popover"
                onClick={() => {
                  setNotificationsOpen((open) => !open);
                  setNotificationsRead(true);
                }}
              >
                <Bell size={18} />
                {notifications.length > 0 && !notificationsRead && <i />}
              </button>
              {notificationsOpen && (
                <section className="notification-popover" id="notification-popover" aria-label="Notificaciones">
                  <header className="notification-header">
                    <div><strong>Notificaciones</strong><span>{notifications.length} por atender</span></div>
                    <button onClick={() => setNotificationsRead(true)}>Marcar como leídas</button>
                  </header>
                  {notifications.length > 0 ? (
                    <div className="notification-list">
                      {notifications.map((transaction) => (
                        <button
                          className="notification-item"
                          key={transaction.id}
                          onClick={() => {
                            setActiveNav("Conciliación");
                            setFilter(transaction.status);
                            setNotificationsOpen(false);
                          }}
                        >
                          <span className={`notification-symbol ${transaction.status}`}><Clock3 size={14} /></span>
                          <span className="notification-copy">
                            <strong>{transaction.status === "review" ? "Movimiento por revisar" : "Movimiento sin conciliar"}</strong>
                            <span>{transaction.name} · {formatAmount(transaction.amount)}</span>
                            <small>{transaction.date}</small>
                          </span>
                          <span className="notification-arrow"><ArrowRight size={14} /></span>
                        </button>
                      ))}
                    </div>
                  ) : (
                    <p className="notification-empty">No tienes movimientos pendientes.</p>
                  )}
                </section>
              )}
            </div>
            <div className="help-menu">
              <button className="help-button" title="Centro de ayuda" aria-expanded={helpOpen} aria-controls="help-popover" onClick={() => { setHelpOpen((open) => !open); setHelpArticleId(null); setNotificationsOpen(false); }}><CircleHelp size={16} /><span>Ayuda</span></button>
              {helpOpen && (
                <section className="help-popover" id="help-popover" aria-label="Centro de ayuda">
                  <div className="help-popover-heading"><div><strong>{activeHelpArticle?.title ?? "¿En qué te ayudamos?"}</strong>{activeHelpArticle && <small>Guía rápida</small>}</div><button className="help-close" aria-label="Cerrar ayuda" onClick={() => setHelpOpen(false)}>×</button></div>
                  {activeHelpArticle ? (
                    <div className="help-article"><button className="help-back" onClick={() => setHelpArticleId(null)}>← Todas las guías</button><p>{activeHelpArticle.description}</p><ol>{activeHelpArticle.steps.map((step) => <li key={step}>{step}</li>)}</ol><button className="button-primary help-action" onClick={() => {
                      if (activeHelpArticle.id === "import") {
                        setActiveNav("Conciliación");
                        setHelpOpen(false);
                      } else {
                        setActiveNav(activeHelpArticle.id === "account" ? "Cuentas" : "Conciliación");
                        if (activeHelpArticle.id === "difference") setFilter("review");
                        if (activeHelpArticle.id === "reconcile") setFilter("pending");
                        setHelpOpen(false);
                      }
                    }}>{activeHelpArticle.action}<ArrowRight size={14} /></button></div>
                  ) : (
                    <div className="help-results">{helpArticles.filter((article) => canImport || article.id !== "import").map((article) => <button className="help-result" key={article.id} onClick={() => setHelpArticleId(article.id)}><span><strong>{article.title}</strong><small>{article.description}</small></span><ArrowRight size={14} /></button>)}</div>
                  )}
                </section>
              )}
            </div>
          </div>
        </header>

        <div className="page-content">
          {activeNav === "Conciliación" ? (
            <ReconciliationWorkspace
              key={sessionUser.id}
              apiBaseUrl={apiBaseUrl}
              isPreview={previewSession}
              sessionKey={sessionUser.id}
              canImport={canImport}
              canPropose={canReconcile}
              canApprove={sessionUser.role === "ADMIN"}
              demoTransactions={initialTransactions}
            />
          ) : renderSecondaryView()}
        </div>
      </section>
      {notice && <div className="toast" role="status"><Check size={16} />{notice}<button aria-label="Cerrar aviso" onClick={() => setNotice("")}>×</button></div>}
    </main>
  );
}