"use client";

import { memo } from "react";
import Image from "next/image";
import Link from "next/link";

function Logo({href = "/"}: {href?: string}) {
  return (
    <Link href={href} className="flex items-center space-x-3 cursor-pointer">
      <Image src="/smartcampus-ink.png" alt="SmartCampus" width={720} height={135} sizes="136px" className="h-auto w-34 max-w-none" priority />
    </Link>
  );
}

export default memo(Logo);
