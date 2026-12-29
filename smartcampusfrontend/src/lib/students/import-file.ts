import type { StudentImportRow } from "@/lib/types/student.types";

const COLUMNS = {
  massar_code: "massarCode", last_name: "lastName", first_name: "firstName", email: "email",
  programme: "programme", year: "year", status: "status",
} as const;
export const IMPORT_COLUMNS = Object.keys(COLUMNS) as (keyof typeof COLUMNS)[];
export const MAX_IMPORT_ROWS = 5000;
export const MAX_IMPORT_BYTES = 5 * 1024 * 1024;

export class ImportFileError extends Error {}

const text = (cell: unknown) => (cell === null || cell === undefined ? "" : String(cell).trim());

/** Turns the cells of a sheet into rows for the API. Values stay as typed; the server reports wrong ones. */
export function toImportRows(cells: unknown[][]): StudentImportRow[] {
  const headers = (cells[0] ?? []).map((cell) => text(cell).toLowerCase().replace(/[\s-]+/g, "_"));
  const missing = IMPORT_COLUMNS.filter((column) => !headers.includes(column));
  if (missing.length) throw new ImportFileError(`Missing ${missing.length === 1 ? "column" : "columns"}: ${missing.join(", ")}.`);
  const rows: StudentImportRow[] = [];
  cells.slice(1).forEach((line, index) => {
    if (line.every((cell) => !text(cell))) return;
    const row = { line: index + 2 } as StudentImportRow;
    for (const column of IMPORT_COLUMNS) row[COLUMNS[column]] = text(line[headers.indexOf(column)]);
    rows.push(row);
  });
  if (!rows.length) throw new ImportFileError("The file has no students.");
  if (rows.length > MAX_IMPORT_ROWS) throw new ImportFileError(`The file has more than ${MAX_IMPORT_ROWS} students.`);
  return rows;
}

export async function readImportFile(file: File): Promise<StudentImportRow[]> {
  if (file.size > MAX_IMPORT_BYTES) throw new ImportFileError("The file is larger than 5 MB.");
  const name = file.name.toLowerCase();
  // The readers are only downloaded when a file is chosen.
  if (name.endsWith(".xlsx")) {
    const { readSheet } = await import("read-excel-file/browser");
    let cells: unknown[][];
    try {
      cells = await readSheet(file);
    } catch {
      throw new ImportFileError("This Excel file could not be read. Save it again as .xlsx or CSV.");
    }
    return toImportRows(cells);
  }
  if (name.endsWith(".csv")) {
    const { default: Papa } = await import("papaparse");
    return toImportRows(Papa.parse<string[]>(await file.text()).data);
  }
  throw new ImportFileError("Choose a .csv or .xlsx file.");
}
