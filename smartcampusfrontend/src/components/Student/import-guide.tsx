import { Download } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardAction, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { downloadCsv, toCsv } from "@/lib/csv";
import { IMPORT_COLUMNS } from "@/lib/students/import-file";
import { PROGRAMMES } from "@/lib/students/studies";

const EXAMPLES = [
  ["X000000001", "Sebti", "Rim", "rim@example.com", "API", "2", "enrolled"],
  ["X000000002", "Tazi", "Omar", "omar@example.com", "MGSI", "3", "graduated"],
  ["X000000003", "Kettani", "Mehdi", "mehdi@example.com", "GI", "1", "expelled"],
];

export function ImportGuide() {
  return <Card><CardHeader><CardTitle>What the file contains</CardTitle><CardDescription>One row per student, with their situation for the new year.</CardDescription>
    <CardAction><Button variant="outline" size="sm" onClick={() => downloadCsv(toCsv([IMPORT_COLUMNS, ...EXAMPLES]), "students-template.csv")}><Download /> Template</Button></CardAction></CardHeader>
    <CardContent className="space-y-4 text-sm">
      <div className="rounded-xl border"><Table className="font-mono text-xs"><TableHeader><TableRow>{IMPORT_COLUMNS.map((column) => <TableHead key={column}>{column}</TableHead>)}</TableRow></TableHeader>
        <TableBody>{EXAMPLES.map((row) => <TableRow key={row[0]}>{row.map((cell, index) => <TableCell key={IMPORT_COLUMNS[index]}>{cell}</TableCell>)}</TableRow>)}</TableBody></Table></div>
      <ul className="list-disc space-y-1.5 pl-5">
        <li><b className="font-semibold">massar_code</b> finds the student. An unknown code creates a new account.</li>
        <li><b className="font-semibold">last_name</b>, <b className="font-semibold">first_name</b> and <b className="font-semibold">email</b> are only used for new accounts.</li>
        <li><b className="font-semibold">programme</b> is {PROGRAMMES.map(({ code }) => code).join(", ")}.</li>
        <li><b className="font-semibold">year</b> is the new year. The same programme and year as now means repeating.</li>
        <li><b className="font-semibold">status</b> is enrolled, graduated or expelled.</li>
      </ul>
    </CardContent></Card>;
}
