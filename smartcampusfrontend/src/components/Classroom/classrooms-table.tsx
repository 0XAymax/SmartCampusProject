"use client";

import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from "@/components/ui/table";
import { Button } from "@/components/ui/button";
import { Badge } from "@/components/ui/badge";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import { MoreHorizontal, Pencil, Trash2, Users, CalendarOff } from "lucide-react";
import {
  CLASSROOM_EQUIPMENT_LABELS,
  CLASSROOM_TYPE_LABELS,
  type Classroom,
  type ClassroomType,
} from "@/lib/types/classroom.types";

const TYPE_VARIANT: Record<ClassroomType, "accent" | "secondary" | "outline"> = {
  REGULAR: "secondary",
  LAB: "accent",
  AMPHI: "outline",
  SPORT: "outline",
  THEATRE: "outline",
};

interface ClassroomsTableProps {
  classrooms: Classroom[];
  onEdit: (classroom: Classroom) => void;
  onDelete: (classroom: Classroom) => void;
  onOutages: (classroom: Classroom) => void;
}

export function ClassroomsTable({
  classrooms,
  onEdit,
  onDelete,
  onOutages,
}: ClassroomsTableProps) {
  if (classrooms.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center rounded-xl border border-dashed py-16 text-center">
        <div className="rounded-full bg-muted p-3 mb-3">
          <Users className="size-6 text-muted-foreground" />
        </div>
        <p className="text-sm font-medium">No classrooms yet</p>
        <p className="text-xs text-muted-foreground mt-1">
          Create your first classroom to get started.
        </p>
      </div>
    );
  }

  return (
    <div className="rounded-xl border">
      <Table>
        <TableHeader>
          <TableRow>
            <TableHead>Name</TableHead>
            <TableHead>Department</TableHead>
            <TableHead>Type</TableHead>
            <TableHead>Equipment</TableHead>
            <TableHead className="text-right">Capacity</TableHead>
            <TableHead className="w-12" />
          </TableRow>
        </TableHeader>
        <TableBody>
          {classrooms.map((classroom) => (
            <TableRow key={classroom.id}>
              <TableCell className="font-medium">{classroom.name}<div className="mt-1 text-xs text-muted-foreground">ID: <span className="select-all font-mono">{classroom.id}</span></div></TableCell>
              <TableCell className="text-muted-foreground">
                {classroom.department}
              </TableCell>
              <TableCell>
                <Badge variant={TYPE_VARIANT[classroom.type]}>
                  {CLASSROOM_TYPE_LABELS[classroom.type]}
                </Badge>
              </TableCell>
              <TableCell className="whitespace-normal">
                {classroom.equipment.length > 0 ? (
                  <div className="flex max-w-xs flex-wrap gap-1">
                    {classroom.equipment.map((item) => (
                      <Badge key={item} variant="outline">
                        {CLASSROOM_EQUIPMENT_LABELS[item]}
                      </Badge>
                    ))}
                  </div>
                ) : (
                  <span className="text-muted-foreground">–</span>
                )}
              </TableCell>
              <TableCell className="text-right tabular-nums">
                {classroom.capacity}
              </TableCell>
              <TableCell>
                <DropdownMenu>
                  <DropdownMenuTrigger asChild>
                    <Button variant="ghost" size="icon-sm">
                      <MoreHorizontal className="size-4" />
                      <span className="sr-only">Actions</span>
                    </Button>
                  </DropdownMenuTrigger>
                  <DropdownMenuContent align="end">
                    <DropdownMenuItem onClick={() => onOutages(classroom)}>
                      <CalendarOff />
                      Manage outages
                    </DropdownMenuItem>
                    <DropdownMenuItem onClick={() => onEdit(classroom)}>
                      <Pencil />
                      Edit
                    </DropdownMenuItem>
                    <DropdownMenuItem
                      variant="destructive"
                      onClick={() => onDelete(classroom)}
                    >
                      <Trash2 />
                      Delete
                    </DropdownMenuItem>
                  </DropdownMenuContent>
                </DropdownMenu>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}
