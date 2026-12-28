"use client";

import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
  DialogDescription,
  DialogFooter,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Textarea } from "@/components/ui/textarea";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { Spinner } from "@/components/ui/spinner";
import { EquipmentSelect } from "@/components/Classroom/equipment-select";
import {
  CLASSROOM_EQUIPMENT,
  CLASSROOM_TYPES,
  CLASSROOM_TYPE_LABELS,
  type Classroom,
  type ClassroomRequest,
} from "@/lib/types/classroom.types";

const classroomSchema = z.object({
  name: z.string().min(1, "Name is required").max(100),
  department: z.string().min(1, "Department is required").max(100),
  type: z.enum(CLASSROOM_TYPES),
  description: z.string().max(1000),
  equipment: z.array(z.enum(CLASSROOM_EQUIPMENT)),
  capacity: z.number().int().positive("Capacity must be a positive number"),
});

type ClassroomFormValues = z.infer<typeof classroomSchema>;

interface ClassroomFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  classroom?: Classroom | null;
  isPending: boolean;
  onSubmit: (data: ClassroomRequest) => void;
}

export function ClassroomFormDialog({
  open,
  onOpenChange,
  classroom,
  isPending,
  onSubmit,
}: ClassroomFormDialogProps) {
  const isEditing = !!classroom;

  const {
    register,
    handleSubmit,
    reset,
    setValue,
    watch,
    formState: { errors },
  } = useForm<ClassroomFormValues>({
    resolver: zodResolver(classroomSchema),
    defaultValues: {
      name: "",
      department: "",
      type: "REGULAR",
      capacity: 30,
      description: "",
      equipment: [],
    },
  });

  useEffect(() => {
    if (open) {
      if (classroom) {
        reset({
          name: classroom.name,
          department: classroom.department,
          type: classroom.type,
          capacity: classroom.capacity,
          description: classroom.description ?? "",
          equipment: classroom.equipment,
        });
      } else {
        reset({ name: "", department: "", type: "REGULAR", capacity: 30, description: "", equipment: [] });
      }
    }
  }, [open, classroom, reset]);

  const selectedType = watch("type");
  const selectedEquipment = watch("equipment");

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>{isEditing ? "Edit Classroom" : "Add Classroom"}</DialogTitle>
          <DialogDescription>
            {isEditing
              ? "Update the classroom details below."
              : "Fill in the details to create a new classroom."}
          </DialogDescription>
        </DialogHeader>

        <form
          onSubmit={handleSubmit(onSubmit)}
          className="flex flex-col gap-4"
        >
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="name">Name</Label>
            <Input
              id="name"
              placeholder="e.g. Room A-101"
              {...register("name")}
              aria-invalid={!!errors.name}
            />
            {errors.name && (
              <p className="text-xs text-destructive">{errors.name.message}</p>
            )}
          </div>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="department">Department</Label>
            <Input
              id="department"
              placeholder="e.g. Computer Science"
              {...register("department")}
              aria-invalid={!!errors.department}
            />
            {errors.department && (
              <p className="text-xs text-destructive">
                {errors.department.message}
              </p>
            )}
          </div>

          <div className="grid grid-cols-2 gap-4">
            <div className="flex flex-col gap-1.5">
              <Label>Type</Label>
              <Select
                value={selectedType}
                onValueChange={(v) =>
                  setValue("type", v as ClassroomFormValues["type"], {
                    shouldValidate: true,
                  })
                }
              >
                <SelectTrigger className="w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {CLASSROOM_TYPES.map((t) => (
                    <SelectItem key={t} value={t}>
                      {CLASSROOM_TYPE_LABELS[t]}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              {errors.type && (
                <p className="text-xs text-destructive">
                  {errors.type.message}
                </p>
              )}
            </div>

            <div className="flex flex-col gap-1.5">
              <Label htmlFor="capacity">Capacity</Label>
              <Input
                id="capacity"
                type="number"
                min={1}
                {...register("capacity", { valueAsNumber: true })}
                aria-invalid={!!errors.capacity}
              />
              {errors.capacity && (
                <p className="text-xs text-destructive">
                  {errors.capacity.message}
                </p>
              )}
            </div>
          </div>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="equipment">Equipment (optional)</Label>
            <EquipmentSelect
              id="equipment"
              value={selectedEquipment}
              onChange={(equipment) => setValue("equipment", equipment, { shouldDirty: true })}
            />
          </div>

          <div className="flex flex-col gap-1.5">
            <Label htmlFor="description">Description (optional)</Label>
            <Textarea id="description" maxLength={1000} {...register("description")} aria-invalid={!!errors.description} />
            {errors.description && <p className="text-xs text-destructive">{errors.description.message}</p>}
          </div>

          <DialogFooter>
            <Button
              type="button"
              variant="outline"
              onClick={() => onOpenChange(false)}
            >
              Cancel
            </Button>
            <Button type="submit" disabled={isPending}>
              {isPending && <Spinner className="mr-1.5" />}
              {isEditing ? "Save Changes" : "Create"}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}
