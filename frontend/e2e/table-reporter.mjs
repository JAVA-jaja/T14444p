const GREEN = '\x1b[32m';
const RED = '\x1b[31m';
const YELLOW = '\x1b[33m';
const RESET = '\x1b[0m';

class TableReporter {
  constructor() {
    this.groups = new Map();
  }

  onTestEnd(test, result) {
    const file = test.location?.file ? test.location.file.replace(/\\/g, '/').split('/').slice(-2).join('/') : 'unknown';
    if (!this.groups.has(file)) {
      this.groups.set(file, []);
    }
    const title = test.title || '';
    const match = title.match(/^(TC-\d+)\s+(.*)$/);
    const tc = match ? match[1] : `TC-${String(this.groups.get(file).length + 1).padStart(2, '0')}`;
    const name = match ? match[2] : title;
    const status = result.status === 'passed' ? 'PASS' : result.status === 'skipped' ? 'SKIP' : 'FAIL';
    this.groups.get(file).push({ tc, name, status });
  }

  onEnd() {
    for (const [file, rows] of this.groups.entries()) {
      const tcWidth = Math.max(4, ...rows.map((r) => r.tc.length));
      const nameWidth = Math.max(9, ...rows.map((r) => r.name.length));
      const resWidth = 6;
      const border = `+${'-'.repeat(tcWidth + 2)}+${'-'.repeat(nameWidth + 2)}+${'-'.repeat(resWidth + 2)}+`;

      console.log(`\n====== ${file} ======`);
      console.log(border);
      console.log(`| ${'TC'.padEnd(tcWidth)} | ${'Test Case'.padEnd(nameWidth)} | ${'Result'.padEnd(resWidth)} |`);
      console.log(border);

      let pass = 0;
      let fail = 0;
      let skip = 0;
      for (const r of rows) {
        let colored;
        if (r.status === 'PASS') {
          pass++;
          colored = `${GREEN}${'PASS'.padEnd(resWidth)}${RESET}`;
        } else if (r.status === 'FAIL') {
          fail++;
          colored = `${RED}${'FAIL'.padEnd(resWidth)}${RESET}`;
        } else {
          skip++;
          colored = `${YELLOW}${'SKIP'.padEnd(resWidth)}${RESET}`;
        }
        console.log(`| ${r.tc.padEnd(tcWidth)} | ${r.name.padEnd(nameWidth)} | ${colored} |`);
      }

      console.log(border);
      const summary = `PASS ${pass} / FAIL ${fail} / SKIP ${skip} / TOTAL ${rows.length}`;
      const innerWidth = tcWidth + nameWidth + resWidth + 8;
      console.log(`| ${summary.padEnd(innerWidth)} |`);
      console.log(border);
    }
  }
}

export default TableReporter;
