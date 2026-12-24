import config from './playwright.config.js'

// Run the deliberate failure only when explicitly selecting this configuration.
export default {
  ...config,
  grepInvert: undefined,
  grep: /RED /,
  reporter: [['list'], ['./e2e/reporters/summary.js', {
    red: true, evidenceDir: 'e2e/results/red-evidence'
  }]]
}
