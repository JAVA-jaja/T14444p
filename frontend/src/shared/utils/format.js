/* Thai date formatting used across all pages. */
export const fmtD = d => d ? new Date(d).toLocaleDateString('th-TH', { day: 'numeric', month: 'short', year: 'numeric' }) : '–'
export const fmtDL = d => d ? new Date(d).toLocaleDateString('th-TH', { day: 'numeric', month: 'long', year: 'numeric' }) : '–'
export const fmtDT = d => d ? new Date(d).toLocaleString('th-TH', { day: 'numeric', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) + ' น.' : '–'
export const fmtNum = n => Number(n).toLocaleString('th-TH')
export const nowISO = () => new Date().toISOString()
