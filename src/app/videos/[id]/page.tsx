import { notFound, redirect } from "next/navigation";
import { prisma } from "@/lib/prisma";
import { slugify } from "@/lib/resource-taxonomy";
import { libraryPlacement, librarySourceSubmenu } from "@/lib/library-hierarchy";
import { resourceVersion } from "@/lib/library-versions";

export default async function VideoPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const resource = await prisma.video.findUnique({ where: { id }, include: { language: true } });
  if (!resource || !resource.language || !resource.isPublished || resource.visibility !== "Published") notFound();
  const query = new URLSearchParams();
  const placement = libraryPlacement(resource);
  const version = resourceVersion(resource.language.code, resource.region);
  if (version) query.set("version", version);
  if (placement.group) query.set("group", placement.group);
  const submenu = librarySourceSubmenu(resource);
  if (submenu) query.set("submenu", slugify(submenu));
  query.set("resource", resource.id);
  redirect(`/resources/${resource.language.code}/${slugify(placement.format)}?${query.toString()}`);
}
