"use client";

import { memo } from "react";
import Image from "next/image";
import Link from "next/link";

function Logo({href = "/"}: {href?: string}) {
  return (
    <Link href={href} className="flex items-center space-x-3 cursor-pointer">
      <Image src="/smartcampus_black.jpeg" alt="SmartCampus" width={120} height={120} priority />
    </Link>
  );
}

export default memo(Logo);
