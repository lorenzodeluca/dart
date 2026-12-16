import { defineConfig } from 'vite'
import { viteSingleFile } from 'vite-plugin-singlefile'

// Bundle JS and CSS into a single self-contained HTML file so it can be opened directly via file://
export default defineConfig({
  plugins: [
    viteSingleFile(),
    {
      name: 'clear-manual-chunks-for-singlefile',
      enforce: 'post',
      configResolved(config) {
        const output = config.build.rollupOptions?.output
        if (Array.isArray(output)) {
          for (const o of output) {
            delete o.manualChunks
          }
        } else if (output && typeof output === 'object') {
          delete output.manualChunks
        }
      },
    },
  ],
})
