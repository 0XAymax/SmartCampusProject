"use client";

import { useMemo, useState } from "react";
import { toast } from "sonner";
import { Plus, School, FlaskConical, Users, Landmark } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { ClassroomsTable } from "@/components/Classroom/classrooms-table";
import { ClassroomFormDialog } from "@/components/Classroom/classroom-form-dialog";
import { OutagesDialog } from "@/components/Classroom/outages-dialog";
import { DeleteClassroomDialog } from "@/components/Classroom/delete-classroom-dialog";
import {
  useClassrooms,
  useCreateClassroom,
  useUpdateClassroom,
  useDeleteClassroom,
} from "@/hooks/use-classrooms";
import type { Classroom, ClassroomRequest } from "@/lib/types/classroom.types";

export default function ClassroomsPage() {
  const { data: classrooms, isLoading } = useClassrooms();

  const [outageClassroom, setOutageClassroom] = useState<Classroom | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editingClassroom, setEditingClassroom] = useState<Classroom | null>(null);

  const [deleteOpen, setDeleteOpen] = useState(false);
  const [deletingClassroom, setDeletingClassroom] = useState<Classroom | null>(null);

  const createMutation = useCreateClassroom();
  const updateMutation = useUpdateClassroom();
  const deleteMutation = useDeleteClassroom();

  const stats = useMemo(() => {
    const list = classrooms ?? [];
    return {
      total: list.length,
      totalCapacity: list.reduce((sum, c) => sum + c.capacity, 0),
      labs: list.filter((c) => c.type === "LAB").length,
      amphis: list.filter((c) => c.type === "AMPHI").length,
    };
  }, [classrooms]);

  function openCreate() {
    setEditingClassroom(null);
    setFormOpen(true);
  }

  function openEdit(classroom: Classroom) {
    setEditingClassroom(classroom);
    setFormOpen(true);
  }

  function openDelete(classroom: Classroom) {
    setDeletingClassroom(classroom);
    setDeleteOpen(true);
  }

  function handleSubmit(data: ClassroomRequest) {
    if (editingClassroom) {
      updateMutation.mutate(
        { id: editingClassroom.id, data },
        {
          onSuccess: () => {
            toast.success("Classroom updated");
            setFormOpen(false);
          },
        }
      );
    } else {
      createMutation.mutate(data, {
        onSuccess: () => {
          toast.success("Classroom created");
          setFormOpen(false);
        },
      });
    }
  }

  function handleDelete() {
    if (!deletingClassroom) return;
    deleteMutation.mutate(deletingClassroom.id, {
      onSuccess: () => {
        toast.success("Classroom deleted");
        setDeleteOpen(false);
      },
    });
  }

  const statCards = [
    { label: "Total Rooms", value: stats.total, icon: School },
    { label: "Total Capacity", value: stats.totalCapacity, icon: Users },
    { label: "Labs", value: stats.labs, icon: FlaskConical },
    { label: "Amphitheatres", value: stats.amphis, icon: Landmark },
  ];

  return (
    <div className="flex flex-1 flex-col gap-6 p-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h2 className="text-display-sm">Classrooms</h2>
          <p className="text-sm text-muted-foreground mt-1">
            Manage campus classrooms, labs, and amphitheatres.
          </p>
        </div>
        <Button onClick={openCreate}>
          <Plus className="size-4" data-icon="inline-start" />
          Add Classroom
        </Button>
      </div>

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {statCards.map((stat) => (
          <Card key={stat.label} size="sm">
            <CardContent className="flex items-start justify-between gap-3">
              <div className="order-2 text-clay">
                <stat.icon aria-hidden="true" className="size-5" strokeWidth={1.5} />
              </div>
              <div>
                <p className="text-sm text-muted-foreground">{stat.label}</p>
                <p className="mt-2 font-heading text-4xl leading-none font-medium tabular-nums">
                  {isLoading ? "–" : stat.value}
                </p>
              </div>
            </CardContent>
          </Card>
        ))}
      </div>

      {isLoading ? (
        <div className="flex flex-col gap-2">
          {Array.from({ length: 5 }).map((_, i) => (
            <Skeleton key={i} className="h-12 w-full rounded-lg" />
          ))}
        </div>
      ) : (
        <ClassroomsTable
          classrooms={classrooms ?? []}
          onOutages={setOutageClassroom}
          onEdit={openEdit}
          onDelete={openDelete}
        />
      )}

      {outageClassroom && <OutagesDialog classroom={outageClassroom} onClose={() => setOutageClassroom(null)} />}

      <ClassroomFormDialog
        open={formOpen}
        onOpenChange={setFormOpen}
        classroom={editingClassroom}
        isPending={createMutation.isPending || updateMutation.isPending}
        onSubmit={handleSubmit}
      />

      <DeleteClassroomDialog
        open={deleteOpen}
        onOpenChange={setDeleteOpen}
        classroom={deletingClassroom}
        isPending={deleteMutation.isPending}
        onConfirm={handleDelete}
      />
    </div>
  );
}
