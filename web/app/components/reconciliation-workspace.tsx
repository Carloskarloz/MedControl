"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { ArrowRight, Check, Clock3, Download, FileUp, LoaderCircle, Sparkles } from "lucide-react";
import styles from "./reconciliation-workspace.module.css";

type DemoTransaction = {
  id: number;
  daysAgo: number;
  name: string;
  detail: string;
  amount: number;
  category: string;
};
type ImportSource = "BANK_STATEMENT" | "ACCOUNTING_RECORDS";
type MatchStatus = "PENDING_APPROVAL" | "APPROVED";
type Movement = {
  id: string;
  bookingDate: string;
  description: string;
  counterparty: string | null;
  reference: string | null;
  amount: number;
  currency: string;
  category: string | null;
  status: string;
};
type Match = {
  id: string;
  bankMovementId: string;
  accountingMovementId: string;
  status: MatchStatus;
  note: string | null;
  createdAt: string;
  approvedAt: string | null;
};
type RemoteMovement = Omit<Movement, "amount"> & { amount: number | string };
type RemoteData = {
  bankMovements: RemoteMovement[];
  accountingMovements: RemoteMovement[];
  matches: Match[];
};
type ImportRow = {
  bookingDate: string;
  description: string;
  counterparty?: string;
  reference?: string;
  amount: number;
  currency: string;
  category?: string;
};

function normalizeHeader(value: string) {
  return value.trim().toLocaleLowerCase("es").normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^a-z0-9]/g, "");
}

function parseCsv(text: string) {
  const firstLine = text.split(/\r?\n/, 1)[0] ?? "";
  const delimiter = (firstLine.match(/;/g)?.length ?? 0) > (firstLine.match(/,/g)?.length ?? 0) ? ";" : ",";
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = "";
  let quoted = false;

  for (let index = 0; index < text.length; index += 1) {
    const character = text[index];
    if (character === '"') {
      if (quoted && text[index + 1] === '"') {
        cell += '"';
        index += 1;
      } else {
        quoted = !quoted;
      }
    } else if (character === delimiter && !quoted) {
      row.push(cell.trim());
      cell = "";
    } else if ((character === "\n" || character === "\r") && !quoted) {
      if (character === "\r" && text[index + 1] === "\n") index += 1;
      row.push(cell.trim());
      if (row.some((value) => value !== "")) rows.push(row);
      row = [];
      cell = "";
    } else {
      cell += character;
    }
  }
  if (quoted) throw new Error("El CSV contiene comillas sin cerrar.");
  row.push(cell.trim());
  if (row.some((value) => value !== "")) rows.push(row);
  return rows;
}

function parseDate(value: string) {
  const input = value.trim();
  const iso = /^(\d{4})-(\d{1,2})-(\d{1,2})$/.exec(input);
  const local = /^(\d{1,2})[/-](\d{1,2})[/-](\d{4})$/.exec(input);
  const parts = iso
    ? [Number(iso[1]), Number(iso[2]), Number(iso[3])]
    : local ? [Number(local[3]), Number(local[2]), Number(local[1])] : null;
  if (!parts) return null;
  const [year, month, day] = parts;
  const date = new Date(Date.UTC(year, month - 1, day));
  if (date.getUTCFullYear() !== year || date.getUTCMonth() + 1 !== month || date.getUTCDate() !== day) return null;
  return date.toISOString().slice(0, 10);
}

function parseAmount(value: string) {
  let input = value.trim().replace(/[^\d,.-]/g, "");
  const negative = input.includes("-") || input.endsWith("-");
  input = input.replace(/-/g, "");
  const lastComma = input.lastIndexOf(",");
  const lastDot = input.lastIndexOf(".");
  let decimalSeparator = "";
  if (lastComma >= 0 && lastDot >= 0) {
    decimalSeparator = lastComma > lastDot ? "," : ".";
  } else if (lastComma >= 0 || lastDot >= 0) {
    const separator = lastComma >= 0 ? "," : ".";
    const digitsAfter = input.length - input.lastIndexOf(separator) - 1;
    if (digitsAfter > 0 && digitsAfter < 3) decimalSeparator = separator;
  }
  if (decimalSeparator) {
    const groupingSeparator = decimalSeparator === "," ? "." : ",";
    input = input.replaceAll(groupingSeparator, "").replace(decimalSeparator, ".");
  } else {
    input = input.replace(/[,.]/g, "");
  }
  const amount = Number(input);
  if (!Number.isFinite(amount)) return null;
  return negative ? -amount : amount;
}

function parseImportRows(text: string): ImportRow[] {
  const csvRows = parseCsv(text);
  if (csvRows.length < 2) throw new Error("El CSV debe incluir encabezados y al menos un movimiento.");
  const headers = csvRows[0].map(normalizeHeader);
  const findColumn = (...names: string[]) => headers.findIndex((header) => names.includes(header));
  const dateColumn = findColumn("fecha", "date", "fechamovimiento", "bookingdate");
  const descriptionColumn = findColumn("descripcion", "detalle", "movimiento", "description", "concepto");
  const amountColumn = findColumn("monto", "amount", "importe", "valor");
  const referenceColumn = findColumn("referencia", "reference", "operacion", "numerooperacion", "nrooperacion", "idoperacion");
  const counterpartyColumn = findColumn("contraparte", "counterparty", "proveedor", "cliente", "beneficiario");
  const categoryColumn = findColumn("categoria", "category");
  const currencyColumn = findColumn("moneda", "currency");
  const directionColumn = findColumn("tipo", "type", "direction", "naturaleza");
  if (dateColumn < 0 || descriptionColumn < 0 || amountColumn < 0) {
    throw new Error("Faltan columnas requeridas: Fecha, Descripción y Monto. Descarga la plantilla para ver el formato.");
  }
  if (csvRows.length > 501) throw new Error("Cada archivo puede incluir un máximo de 500 movimientos.");

  return csvRows.slice(1).map((cells, index) => {
    const rowNumber = index + 2;
    const bookingDate = parseDate(cells[dateColumn] ?? "");
    const description = (cells[descriptionColumn] ?? "").trim();
    const rawAmount = parseAmount(cells[amountColumn] ?? "");
    if (!bookingDate || !description || rawAmount === null) {
      throw new Error(`Revisa la fecha, descripción y monto de la fila ${rowNumber}.`);
    }
    const direction = normalizeHeader(cells[directionColumn] ?? "");
    const isExpense = ["egreso", "cargo", "compra", "pago", "giro", "debe"].includes(direction);
    const isIncome = ["ingreso", "abono", "venta", "deposito", "haber"].includes(direction);
    const amount = rawAmount >= 0 && isExpense ? -rawAmount : rawAmount < 0 && isIncome ? Math.abs(rawAmount) : rawAmount;
    const currency = (cells[currencyColumn] ?? "CLP").trim().toUpperCase() || "CLP";
    if (!/^[A-Z]{3}$/.test(currency)) throw new Error(`La moneda de la fila ${rowNumber} debe ser un código de 3 letras.`);
    return {
      bookingDate,
      description,
      amount,
      currency,
      ...(cells[counterpartyColumn]?.trim() ? { counterparty: cells[counterpartyColumn].trim() } : {}),
      ...(cells[referenceColumn]?.trim() ? { reference: cells[referenceColumn].trim() } : {}),
      ...(cells[categoryColumn]?.trim() ? { category: cells[categoryColumn].trim() } : {}),
    };
  });
}

function formatAmount(amount: number, currency: string) {
  return new Intl.NumberFormat("es-CL", { style: "currency", currency, maximumFractionDigits: 2 }).format(Math.abs(amount));
}

function formatDate(value: string) {
  return new Intl.DateTimeFormat("es-CL", { dateStyle: "medium", timeZone: "UTC" }).format(new Date(`${value.slice(0, 10)}T12:00:00.000Z`));
}

function movementSourceRows(transactions: DemoTransaction[]): { bank: Movement[]; accounting: Movement[]; matches: Match[] } {
  const bank = transactions.map((transaction) => {
    const date = new Date();
    date.setDate(date.getDate() - transaction.daysAgo);
    return {
      id: `demo-bank-${transaction.id}`,
      bookingDate: date.toISOString().slice(0, 10),
      description: transaction.name,
      counterparty: transaction.detail.split(" · ")[0] || null,
      reference: transaction.detail.split(" · ")[1] || null,
      amount: transaction.amount,
      currency: "CLP",
      category: transaction.category,
      status: "PENDING",
    };
  });
  const accounting = transactions.filter((transaction) => transaction.id !== 8).map((transaction) => {
    const date = new Date();
    date.setDate(date.getDate() - transaction.daysAgo);
    return {
      id: `demo-ledger-${transaction.id}`,
      bookingDate: date.toISOString().slice(0, 10),
      description: transaction.id === 3 ? "Pago de arriendo" : transaction.name,
      counterparty: transaction.detail.split(" · ")[0] || null,
      reference: transaction.detail.split(" · ")[1] || null,
      amount: transaction.id === 4 ? -48000 : transaction.amount,
      currency: "CLP",
      category: transaction.category,
      status: "PENDING",
    };
  });
  const extraDate = new Date();
  extraDate.setDate(extraDate.getDate() - 2);
  accounting.push({
    id: "demo-ledger-extra",
    bookingDate: extraDate.toISOString().slice(0, 10),
    description: "Factura asesoría contable",
    counterparty: "ASESORÍAS CENTRO",
    reference: "FAC-2026-120",
    amount: -120000,
    currency: "CLP",
    category: "Servicios",
    status: "PENDING",
  });
  const matches: Match[] = [{
    id: "demo-match-1",
    bankMovementId: "demo-bank-1",
    accountingMovementId: "demo-ledger-1",
    status: "PENDING_APPROVAL",
    note: "Coincidencia exacta sugerida.",
    createdAt: new Date().toISOString(),
    approvedAt: null,
  }];
  return { bank, accounting, matches };
}

function movementDisplayName(movement: Movement) {
  return movement.counterparty
    ? `${movement.description} · ${movement.counterparty}`
    : movement.description;
}

export default function ReconciliationWorkspace({
  apiBaseUrl,
  isPreview,
  sessionKey,
  canImport,
  canPropose,
  canApprove,
  demoTransactions,
}: {
  apiBaseUrl: string;
  isPreview: boolean;
  sessionKey: string;
  canImport: boolean;
  canPropose: boolean;
  canApprove: boolean;
  demoTransactions: DemoTransaction[];
}) {
  const [demoData] = useState(() => isPreview
    ? movementSourceRows(demoTransactions)
    : { bank: [], accounting: [], matches: [] });
  const [bankMovements, setBankMovements] = useState<Movement[]>(demoData.bank);
  const [accountingMovements, setAccountingMovements] = useState<Movement[]>(demoData.accounting);
  const [matches, setMatches] = useState<Match[]>(demoData.matches);
  const [loading, setLoading] = useState(!isPreview);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [selectedLedgerByBank, setSelectedLedgerByBank] = useState<Record<string, string>>({});
  const [bankName, setBankName] = useState("Banco de Chile");
  const [accountName, setAccountName] = useState("Cuenta empresa ···· 4821");

  const refreshFromApi = useCallback(async () => {
    const response = await fetch(`${apiBaseUrl}/reconciliation`, { credentials: "include", cache: "no-store" });
    const data = await response.json() as RemoteData & { error?: { message?: string } };
    if (!response.ok) throw new Error(data.error?.message ?? "No se pudieron cargar los movimientos.");
    setBankMovements(data.bankMovements.map((item) => ({ ...item, amount: Number(item.amount), bookingDate: item.bookingDate.slice(0, 10) })));
    setAccountingMovements(data.accountingMovements.map((item) => ({ ...item, amount: Number(item.amount), bookingDate: item.bookingDate.slice(0, 10) })));
    setMatches(data.matches);
  }, [apiBaseUrl]);

  useEffect(() => {
    let active = true;
    if (isPreview) return () => { active = false; };
    void Promise.resolve().then(refreshFromApi).catch((loadError: unknown) => {
      if (active) setError(loadError instanceof Error ? loadError.message : "No se pudieron cargar los movimientos.");
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, [demoTransactions, isPreview, refreshFromApi, sessionKey]);

  const matchByBank = useMemo(() => new Map(matches.map((match) => [match.bankMovementId, match])), [matches]);
  const matchByLedger = useMemo(() => new Map(matches.map((match) => [match.accountingMovementId, match])), [matches]);
  const pendingMatches = matches.filter((match) => match.status === "PENDING_APPROVAL");
  const availableLedgerMovements = accountingMovements.filter((movement) => !matchByLedger.has(movement.id));

  function getSuggestion(bankMovement: Movement) {
    const exactAmount = availableLedgerMovements.filter((movement) =>
      movement.amount === bankMovement.amount && movement.currency === bankMovement.currency);
    const bankDate = new Date(`${bankMovement.bookingDate}T00:00:00.000Z`).getTime();
    return exactAmount.find((movement) => {
      if (bankMovement.reference && movement.reference && bankMovement.reference === movement.reference) return true;
      const ledgerDate = new Date(`${movement.bookingDate}T00:00:00.000Z`).getTime();
      return Math.abs(bankDate - ledgerDate) <= 3 * 24 * 60 * 60 * 1000;
    });
  }

  async function submitImport(file: File, source: ImportSource) {
    setError("");
    setNotice("");
    setBusy(true);
    try {
      if (file.size > 2_000_000) throw new Error("El archivo supera el límite de 2 MB.");
      if (source === "BANK_STATEMENT" && (!bankName.trim() || !accountName.trim())) {
        throw new Error("Indica el banco y la cuenta antes de importar la cartola.");
      }
      const rows = parseImportRows(await file.text());
      if (isPreview) {
        const imported = rows.map((row, index) => ({
          id: `demo-import-${source}-${Date.now()}-${index}`,
          ...row,
          counterparty: row.counterparty ?? null,
          reference: row.reference ?? null,
          category: row.category ?? null,
          status: "PENDING",
        }));
        if (source === "BANK_STATEMENT") setBankMovements((current) => [...imported, ...current]);
        else setAccountingMovements((current) => [...imported, ...current]);
      } else {
        const response = await fetch(`${apiBaseUrl}/reconciliation/imports`, {
          method: "POST",
          credentials: "include",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            source,
            fileName: file.name,
            ...(source === "BANK_STATEMENT" ? { bankAccount: { bankName, displayName: accountName } } : {}),
            rows,
          }),
        });
        const data = await response.json() as { imported?: number; error?: { message?: string } };
        if (!response.ok) throw new Error(data.error?.message ?? "No se pudo importar el archivo.");
        await refreshFromApi();
        setNotice(`${data.imported ?? rows.length} movimientos importados correctamente.`);
      }
      if (isPreview) setNotice(`${rows.length} movimientos agregados a la vista previa local.`);
    } catch (importError) {
      setError(importError instanceof Error ? importError.message : "No se pudo importar el archivo.");
    } finally {
      setBusy(false);
    }
  }

  async function proposeMatch(bankMovement: Movement, accountingMovementId: string) {
    if (!accountingMovementId) return;
    setError("");
    setNotice("");
    setBusy(true);
    const suggestion = accountingMovements.find((movement) => movement.id === accountingMovementId);
    const note = suggestion && suggestion.amount === bankMovement.amount
      ? "Monto coincidente; requiere revisión del responsable."
      : "Vínculo manual pendiente de revisión.";
    try {
      if (isPreview) {
        setMatches((current) => [...current, {
          id: `demo-match-${Date.now()}`,
          bankMovementId: bankMovement.id,
          accountingMovementId,
          status: "PENDING_APPROVAL",
          note,
          createdAt: new Date().toISOString(),
          approvedAt: null,
        }]);
      } else {
        const response = await fetch(`${apiBaseUrl}/reconciliation/matches`, {
          method: "POST",
          credentials: "include",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ bankMovementId: bankMovement.id, accountingMovementId, note }),
        });
        const data = await response.json() as { error?: { message?: string } };
        if (!response.ok) throw new Error(data.error?.message ?? "No se pudo proponer la conciliación.");
        await refreshFromApi();
      }
      setNotice("Propuesta enviada para revisión y aprobación.");
    } catch (matchError) {
      setError(matchError instanceof Error ? matchError.message : "No se pudo proponer la conciliación.");
    } finally {
      setBusy(false);
    }
  }

  async function approveMatch(match: Match) {
    setError("");
    setNotice("");
    setBusy(true);
    try {
      if (isPreview) {
        setMatches((current) => current.map((item) => item.id === match.id
          ? { ...item, status: "APPROVED", approvedAt: new Date().toISOString() }
          : item));
        setBankMovements((current) => current.map((movement) => movement.id === match.bankMovementId
          ? { ...movement, status: "RECONCILED" }
          : movement));
        setAccountingMovements((current) => current.map((movement) => movement.id === match.accountingMovementId
          ? { ...movement, status: "RECONCILED" }
          : movement));
      } else {
        const response = await fetch(`${apiBaseUrl}/reconciliation/matches/${match.id}/approve`, {
          method: "PATCH",
          credentials: "include",
        });
        const data = await response.json() as { error?: { message?: string } };
        if (!response.ok) throw new Error(data.error?.message ?? "No se pudo aprobar la propuesta.");
        await refreshFromApi();
      }
      setNotice("Conciliación aprobada.");
    } catch (approvalError) {
      setError(approvalError instanceof Error ? approvalError.message : "No se pudo aprobar la propuesta.");
    } finally {
      setBusy(false);
    }
  }

  function downloadTemplate(source: ImportSource) {
    const header = "fecha;descripcion;monto;referencia;contraparte;categoria;moneda;tipo";
    const sample = source === "BANK_STATEMENT"
      ? "15/11/2026;Transferencia recibida;150000;458721;Cliente Ejemplo;Ventas;CLP;Ingreso"
      : "15/11/2026;Factura proveedor;-150000;458721;Proveedor Ejemplo;Servicios;CLP;Egreso";
    const url = URL.createObjectURL(new Blob(["\uFEFF", header, "\n", sample, "\n"], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = source === "BANK_STATEMENT" ? "plantilla-cartola.csv" : "plantilla-registros-contables.csv";
    link.click();
    URL.revokeObjectURL(url);
  }

  const matchedCount = matches.filter((match) => match.status === "APPROVED").length;
  const bankUnmatched = bankMovements.filter((movement) => !matchByBank.has(movement.id)).length;
  const ledgerUnmatched = accountingMovements.filter((movement) => !matchByLedger.has(movement.id)).length;

  return (
    <div className={styles.workspace}>
      <header className={styles.heading}>
        <div>
          <span className={styles.eyebrow}>CONCILIACIÓN</span>
          <h1>Conciliación bancaria</h1>
          <p>Importa la cartola y los registros contables por separado. Revisa las coincidencias antes de aprobar.</p>
        </div>
        {isPreview && <span className={styles.previewBadge}>Vista previa · datos de ejemplo</span>}
      </header>

      <section className={styles.metrics} aria-label="Estado de conciliación">
        <article><span>Cartola bancaria</span><strong>{bankMovements.length}</strong><small>{bankUnmatched} sin vincular</small></article>
        <article><span>Registros contables</span><strong>{accountingMovements.length}</strong><small>{ledgerUnmatched} sin vincular</small></article>
        <article><span>Aprobados</span><strong>{matchedCount}</strong><small>de {matches.length} propuestas</small></article>
        <article><span>Pendientes de revisión</span><strong>{pendingMatches.length}</strong><small>requieren aprobación</small></article>
      </section>

      {error && <p className={styles.error} role="alert">{error}</p>}
      {notice && <p className={styles.notice} role="status"><Check size={15} />{notice}</p>}

      <section className={styles.importGrid} aria-label="Importar fuentes">
        <article className={styles.importCard}>
          <div className={styles.importTitle}><span className={styles.sourceIcon}><FileUp size={17} /></span><div><h2>Cartola bancaria</h2><p>Movimientos informados por el banco.</p></div></div>
          <label className={styles.fieldLabel}>Banco<input value={bankName} onChange={(event) => setBankName(event.target.value)} disabled={!canImport || busy} /></label>
          <label className={styles.fieldLabel}>Cuenta<input value={accountName} onChange={(event) => setAccountName(event.target.value)} disabled={!canImport || busy} /></label>
          <div className={styles.importActions}>
            <label className={`${styles.uploadButton} ${!canImport || busy ? styles.disabled : ""}`}>
              <FileUp size={15} />{busy ? "Procesando…" : "Importar CSV"}
              <input type="file" accept=".csv,text/csv" disabled={!canImport || busy} onChange={(event) => {
                const file = event.target.files?.[0];
                if (file) void submitImport(file, "BANK_STATEMENT");
                event.currentTarget.value = "";
              }} />
            </label>
            <button type="button" className={styles.templateButton} onClick={() => downloadTemplate("BANK_STATEMENT")}><Download size={14} /> Plantilla</button>
          </div>
        </article>
        <article className={styles.importCard}>
          <div className={styles.importTitle}><span className={`${styles.sourceIcon} ${styles.ledgerIcon}`}><FileUp size={17} /></span><div><h2>Registros contables</h2><p>Ingresos y egresos del sistema contable.</p></div></div>
          <p className={styles.sourceHint}>Fuente: contabilidad de la empresa; no se mezcla con la cartola.</p>
          <div className={styles.importActions}>
            <label className={`${styles.uploadButton} ${!canImport || busy ? styles.disabled : ""}`}>
              <FileUp size={15} />{busy ? "Procesando…" : "Importar CSV"}
              <input type="file" accept=".csv,text/csv" disabled={!canImport || busy} onChange={(event) => {
                const file = event.target.files?.[0];
                if (file) void submitImport(file, "ACCOUNTING_RECORDS");
                event.currentTarget.value = "";
              }} />
            </label>
            <button type="button" className={styles.templateButton} onClick={() => downloadTemplate("ACCOUNTING_RECORDS")}><Download size={14} /> Plantilla</button>
          </div>
        </article>
      </section>

      <p className={styles.csvHelp}>CSV UTF-8 · columnas mínimas: Fecha, Descripción y Monto. También admite referencia, contraparte, categoría, moneda y tipo. Máximo 500 filas por archivo; Excel/PDF y conexión automática al banco aún no están habilitados.</p>

      {loading ? (
        <div className={styles.loading}><LoaderCircle size={18} /> Cargando movimientos…</div>
      ) : (
        <>
          <section className={styles.sourceGrid}>
            <article className={styles.panel}>
              <header className={styles.panelHeader}><div><span className={styles.sourceLabel}>FUENTE 2</span><h2>Registros contables</h2></div><span className={styles.countBadge}>{accountingMovements.length} mov.</span></header>
              <div className={styles.tableScroll}>
                <table><thead><tr><th>FECHA / REGISTRO</th><th>TIPO</th><th>IMPORTE</th><th>VÍNCULO</th></tr></thead><tbody>
                  {accountingMovements.map((movement) => {
                    const match = matchByLedger.get(movement.id);
                    return (
                      <tr key={movement.id}>
                        <td><strong>{movementDisplayName(movement)}</strong><small>{formatDate(movement.bookingDate)}{movement.reference ? ` · Ref. ${movement.reference}` : ""}</small></td>
                        <td><span className={`${styles.directionPill} ${movement.amount > 0 ? styles.income : styles.expense}`}>{movement.amount > 0 ? "Ingreso" : "Egreso"}</span></td>
                        <td className={movement.amount >= 0 ? styles.credit : styles.debit}>{movement.amount > 0 ? "+" : "−"}{formatAmount(movement.amount, movement.currency)}</td>
                        <td>{match ? <span className={`${styles.matchStatus} ${match.status === "APPROVED" ? styles.approved : ""}`}><span />{match.status === "APPROVED" ? "Aprobado" : "Por aprobar"}</span> : <span className={styles.unmatched}>Sin vincular</span>}</td>
                      </tr>
                    );
                  })}
                  {accountingMovements.length === 0 && <tr><td className={styles.empty} colSpan={4}>Aún no hay registros contables. Importa un CSV para comenzar.</td></tr>}
                </tbody></table>
              </div>
            </article>

            <article className={styles.panel}>
              <header className={styles.panelHeader}><div><span className={styles.sourceLabel}>FUENTE 1</span><h2>Cartola bancaria</h2></div><span className={styles.countBadge}>{bankMovements.length} mov.</span></header>
              <div className={styles.tableScroll}>
                <table><thead><tr><th>FECHA / OPERACIÓN</th><th>TIPO</th><th>IMPORTE</th><th>VÍNCULO</th></tr></thead><tbody>
                  {bankMovements.map((movement) => {
                    const match = matchByBank.get(movement.id);
                    const suggestion = getSuggestion(movement);
                    const selectedId = selectedLedgerByBank[movement.id] ?? suggestion?.id ?? "";
                    return (
                      <tr key={movement.id}>
                        <td><strong>{movementDisplayName(movement)}</strong><small>{formatDate(movement.bookingDate)}{movement.reference ? ` · Ref. ${movement.reference}` : ""}</small></td>
                        <td><span className={`${styles.directionPill} ${movement.amount > 0 ? styles.income : styles.expense}`}>{movement.amount > 0 ? "Ingreso" : "Egreso"}</span></td>
                        <td className={movement.amount >= 0 ? styles.credit : styles.debit}>{movement.amount > 0 ? "+" : "−"}{formatAmount(movement.amount, movement.currency)}</td>
                        <td className={styles.matchCell}>
                          {match ? <span className={`${styles.matchStatus} ${match.status === "APPROVED" ? styles.approved : ""}`}><span />{match.status === "APPROVED" ? "Aprobado" : "Por aprobar"}</span> : (
                            <>
                              {suggestion && <small className={styles.suggested}><Sparkles size={12} /> Posible coincidencia</small>}
                              <select aria-label={`Registro contable para ${movement.description}`} disabled={!canPropose || busy || availableLedgerMovements.length === 0} value={selectedId} onChange={(event) => setSelectedLedgerByBank((current) => ({ ...current, [movement.id]: event.target.value }))}>
                                <option value="">Selecciona un registro</option>
                                {availableLedgerMovements.map((candidate) => <option key={candidate.id} value={candidate.id}>{candidate.description} · {formatAmount(candidate.amount, candidate.currency)}</option>)}
                              </select>
                              {canPropose && <button className={styles.proposeButton} type="button" disabled={busy || !selectedId} onClick={() => void proposeMatch(movement, selectedId)}>Proponer <ArrowRight size={13} /></button>}
                              {!canPropose && <span className={styles.unmatched}>Sin vincular</span>}
                            </>
                          )}
                        </td>
                      </tr>
                    );
                  })}
                  {bankMovements.length === 0 && <tr><td className={styles.empty} colSpan={4}>Aún no hay movimientos de la cartola. Importa un CSV para comenzar.</td></tr>}
                </tbody></table>
              </div>
            </article>
          </section>

          <section className={styles.reviewPanel}>
            <header className={styles.panelHeader}><div><span className={styles.sourceLabel}>REVISIÓN</span><h2>Propuestas de conciliación</h2></div><span className={styles.countBadge}>{pendingMatches.length} pendientes</span></header>
            {pendingMatches.length ? (
              <div className={styles.proposalList}>
                {pendingMatches.map((match) => {
                  const bank = bankMovements.find((movement) => movement.id === match.bankMovementId);
                  const ledger = accountingMovements.find((movement) => movement.id === match.accountingMovementId);
                  if (!bank || !ledger) return null;
                  return (
                    <div className={styles.proposal} key={match.id}>
                      <span className={styles.clockIcon}><Clock3 size={15} /></span>
                      <div className={styles.proposalCopy}><strong>{bank.description} <span>↔</span> {ledger.description}</strong><small>{match.note ?? "Revisa monto, fecha y referencia antes de aprobar."}</small></div>
                      <span className={styles.proposalAmount}>{formatAmount(bank.amount, bank.currency)} <span>vs.</span> {formatAmount(ledger.amount, ledger.currency)}</span>
                      {canApprove ? <button className={styles.approveButton} type="button" disabled={busy} onClick={() => void approveMatch(match)}><Check size={14} /> Aprobar</button> : <span className={styles.awaiting}>Esperando supervisor</span>}
                    </div>
                  );
                })}
              </div>
            ) : <p className={styles.noProposals}>No hay propuestas pendientes. Vincula movimientos de ambas fuentes para enviarlos a revisión.</p>}
          </section>
          <p className={styles.disclaimer}>Las coincidencias se proponen, no se aprueban automáticamente. La aprobación registra quién validó la conciliación.</p>
        </>
      )}
    </div>
  );
}
