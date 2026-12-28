"use client";

import { ChevronDown } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  DropdownMenu,
  DropdownMenuCheckboxItem,
  DropdownMenuContent,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";
import {
  CLASSROOM_EQUIPMENT,
  CLASSROOM_EQUIPMENT_LABELS,
  type ClassroomEquipment,
} from "@/lib/types/classroom.types";

interface EquipmentSelectProps {
  id: string;
  value: ClassroomEquipment[];
  onChange: (value: ClassroomEquipment[]) => void;
}

export function EquipmentSelect({ id, value, onChange }: EquipmentSelectProps) {
  function toggle(item: ClassroomEquipment, checked: boolean) {
    onChange(checked ? [...value, item] : value.filter((v) => v !== item));
  }

  return (
    <div className="flex flex-col gap-1.5">
      <DropdownMenu>
        <DropdownMenuTrigger asChild>
          <Button
            id={id}
            type="button"
            variant="outline"
            className="w-full justify-between font-normal"
          >
            {value.length > 0 ? `${value.length} selected` : "Select equipment"}
            <ChevronDown className="size-4 text-muted-foreground" />
          </Button>
        </DropdownMenuTrigger>
        <DropdownMenuContent className="max-h-64">
          {CLASSROOM_EQUIPMENT.map((item) => (
            <DropdownMenuCheckboxItem
              key={item}
              checked={value.includes(item)}
              onCheckedChange={(checked) => toggle(item, checked)}
              onSelect={(event) => event.preventDefault()}
            >
              {CLASSROOM_EQUIPMENT_LABELS[item]}
            </DropdownMenuCheckboxItem>
          ))}
        </DropdownMenuContent>
      </DropdownMenu>
      {value.length > 0 && (
        <div className="flex flex-wrap gap-1">
          {value.map((item) => (
            <Badge key={item} variant="secondary">
              {CLASSROOM_EQUIPMENT_LABELS[item]}
            </Badge>
          ))}
        </div>
      )}
    </div>
  );
}
