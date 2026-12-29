/** Quotes every value, and neutralises text that a spreadsheet would run as a formula. */
export function toCsv(rows: (string | number)[][]): string {
  return rows.map((row) => row.map((value) => {
    const cell = String(value);
    return `"${(/^[=+\-@\t\r]/.test(cell) ? `'${cell}` : cell).replaceAll('"', '""')}"`;
  }).join(",")).join("\r\n");
}

export function downloadCsv(csv: string, fileName: string) {
  // The byte order mark makes Excel read accents correctly.
  const url = URL.createObjectURL(new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" }));
  const link = document.createElement("a");
  link.href = url;
  link.download = fileName;
  link.click();
  // Revoking in the same task can cancel the download in some browsers.
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
