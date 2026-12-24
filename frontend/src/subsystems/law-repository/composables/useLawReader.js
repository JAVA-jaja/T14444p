import { useDetailQuery } from '@/shared/composables/useDetailQuery'

/* The law pop-up: ?read=L9 shows the law, ?read=L9:2 its version 2 (full text). LawDetailDialog shows it. */
export function useLawReader () {
  const { value, link, close } = useDetailQuery('read')
  return { value, close, readLaw: (id, versionNo) => link(versionNo ? `${id}:${versionNo}` : id) }
}
