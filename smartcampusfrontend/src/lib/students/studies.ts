export type Programme = "API" | "GI" | "IID" | "MGSI" | "IRIC" | "GE" | "GPEE" | "IMSD" | "STI";
export type Enrolment = "ENROLLED" | "GRADUATED" | "EXPELLED";
export type Cycle = "PREPARATORY" | "ENGINEERING" | "MASTER" | "DOCTORATE";

export const CYCLE_LABELS: Record<Cycle, string> = {
  PREPARATORY: "Preparatory", ENGINEERING: "Engineering", MASTER: "Master", DOCTORATE: "Doctorate",
};
export const ENROLMENT_LABELS: Record<Enrolment, string> = {
  ENROLLED: "Enrolled", GRADUATED: "Graduated", EXPELLED: "Expelled",
};

export interface ProgrammeInfo {
  code: Programme;
  name: string;
  cycle: Cycle;
  /** Must match the number of years in the backend `Programme` enum. */
  years: number;
  department?: string;
}

/** Programmes of ENSA Khouribga, in display order. */
export const PROGRAMMES: ProgrammeInfo[] = [
  { code: "API", name: "Années Préparatoires Intégrées", cycle: "PREPARATORY", years: 2 },
  { code: "GI", name: "Génie Informatique", cycle: "ENGINEERING", years: 3, department: "Mathématiques et Informatique" },
  { code: "IID", name: "Informatique et Ingénierie des Données", cycle: "ENGINEERING", years: 3, department: "Mathématiques et Informatique" },
  { code: "MGSI", name: "Management et Gouvernance des Systèmes d’Information", cycle: "ENGINEERING", years: 3, department: "Mathématiques et Informatique" },
  { code: "IRIC", name: "Ingénierie des Réseaux Intelligents et Cybersécurité", cycle: "ENGINEERING", years: 3, department: "Réseaux et Télécommunications" },
  { code: "GE", name: "Génie Électrique", cycle: "ENGINEERING", years: 3, department: "Génie Électrique" },
  { code: "GPEE", name: "Génie des Procédés, de l’Énergie et de l’Environnement", cycle: "ENGINEERING", years: 3, department: "Génie des Procédés" },
  { code: "IMSD", name: "Informatique et Mathématiques pour la Science des Données", cycle: "MASTER", years: 2 },
  { code: "STI", name: "Sciences et Techniques de l’Ingénieur", cycle: "DOCTORATE", years: 4 },
];

export const YEAR_LABELS = ["1st year", "2nd year", "3rd year", "4th year +"];
export const MASSAR_PATTERN = "[A-Za-z][0-9]{9}";

export function programmeInfo(code: Programme): ProgrammeInfo {
  return PROGRAMMES.find((programme) => programme.code === code)!;
}

export function yearLabel(programme: Programme, year: number): string {
  return programme === "API" ? `API${year}` : YEAR_LABELS[year - 1];
}

export function studiesLabel(programme: Programme | null, year: number | null): string {
  if (!programme || !year) return "Not set";
  return programme === "API" ? `API${year}` : `${programme}, ${YEAR_LABELS[year - 1]}`;
}
