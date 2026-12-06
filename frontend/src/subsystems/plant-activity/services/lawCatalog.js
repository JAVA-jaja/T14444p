/* Read-only list of laws from ระบบคลังกฎหมายและมาตรฐาน, used to pick a "law" legal reference (U11).
   This subsystem never edits laws. import.meta.glob keeps the build working when the law subsystem is not
   in this app (another team's copy): then only external references (title + link) can be added. */
const found = import.meta.glob('/src/subsystems/law-repository/services/lawRepositoryApi.js')
const loader = Object.values(found)[0]

export const lawCatalogAvailable = !!loader

/** → [{ id, name, type }] */
export async function listLaws () {
  if (!loader) return []
  const { lawRepositoryApi } = await loader()
  const laws = await lawRepositoryApi.listLaws()
  return laws.map(l => ({ id: l.id, name: l.name, type: l.type }))
}
