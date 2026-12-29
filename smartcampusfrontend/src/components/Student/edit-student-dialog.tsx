"use client";

import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { ChoiceGroup } from "@/components/Student/choice-group";
import { StudiesFields, completeStudies, type StudiesForm } from "@/components/Student/studies-fields";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { ENROLMENT_LABELS, programmeInfo, type Enrolment } from "@/lib/students/studies";
import type { UpdateStudiesRequest } from "@/lib/types/student.types";
import type { User } from "@/lib/types/user.types";
import { studentService } from "@/services/student.service";

const ENROLMENTS = (Object.keys(ENROLMENT_LABELS) as Enrolment[]).map((value) => ({ value, label: ENROLMENT_LABELS[value] }));

export function EditStudentDialog({ student, onClose }: { student: User; onClose: () => void }) {
  const queryClient = useQueryClient();
  const current = student.enrolment ?? "ENROLLED";
  const [studies, setStudies] = useState<StudiesForm>({
    massarCode: student.massarCode ?? "", programme: student.programme, studyYear: student.studyYear,
    cycle: student.programme && programmeInfo(student.programme).cycle,
  });
  const [enrolment, setEnrolment] = useState<Enrolment>(current);
  const save = useMutation({
    mutationFn: (data: UpdateStudiesRequest) => studentService.updateStudies(student.id, data),
    onSuccess: () => { queryClient.invalidateQueries({ queryKey: ["users"] }); toast.success("Student updated"); onClose(); },
  });
  const complete = completeStudies(studies);
  const leaving = enrolment !== "ENROLLED" && enrolment !== current;

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (complete) save.mutate({ ...complete, enrolment });
  }

  return <Dialog open onOpenChange={(open) => { if (!open && !save.isPending) onClose(); }}>
    <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-lg">
      <DialogHeader><DialogTitle>Edit student</DialogTitle><DialogDescription>Change the studies or the enrolment of {student.fullName}.</DialogDescription></DialogHeader>
      <form onSubmit={submit} className="space-y-4">
        <StudiesFields value={studies} onChange={setStudies} />
        <ChoiceGroup label="Enrolment" options={ENROLMENTS} value={enrolment} onChange={setEnrolment} />
        {leaving && <div role="status" className={`rounded-xl p-4 text-sm ${enrolment === "EXPELLED" ? "bg-destructive/10 text-destructive" : "bg-secondary"}`}>
          <p className="font-semibold">This student will lose access</p>
          <ul className="mt-1.5 list-disc space-y-0.5 pl-5"><li>They can no longer sign in.</li><li>Their upcoming reservations are cancelled and their invitations declined.</li><li>Past reservations and problem reports are kept.</li></ul>
        </div>}
        {enrolment === "ENROLLED" && current !== "ENROLLED" && <p role="status" className="rounded-xl bg-secondary p-4 text-sm">This student will be able to sign in again. Cancelled reservations are not restored.</p>}
        <DialogFooter><Button type="button" variant="outline" disabled={save.isPending} onClick={onClose}>Cancel</Button>
          <Button type="submit" variant={leaving && enrolment === "EXPELLED" ? "destructive" : "default"} disabled={!complete || save.isPending}>{save.isPending ? "Saving…" : leaving && enrolment === "EXPELLED" ? "Expel student" : "Save changes"}</Button></DialogFooter>
      </form>
    </DialogContent>
  </Dialog>;
}
