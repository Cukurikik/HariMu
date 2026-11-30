/**
 * Cloudflare Workers AI - Text Generation Examples
 *
 * This template demonstrates:
 * - Basic text generation (prompt and messages)
 * - Streaming responses (RECOMMENDED for production)
 * - Chat completions with conversation history
 * - Structured output with JSON
 * - Error handling and retry logic
 * - Rate limit management
 */

export interface Env {
  AI: Ai;
}

// Plain-Worker style (no framework): one fetch handler routes by method
// + path. Hono is not a dependency of this repo — do not reintroduce it.

function json(data: unknown, status = 200): Response {
  return Response.json(data, { status });
}


// ============================================================================
// Error Handling with Retry
// ============================================================================

/**
 * Retry logic for rate limits and transient errors
 */

async function runWithRetry(
  ai: Ai,
  model: string,
  inputs: any,
  maxRetries = 3
): Promise<any> {
  let lastError: Error;

  for (let i = 0; i < maxRetries; i++) {
    try {
      return await ai.run(model, inputs);
    } catch (error) {
      lastError = error as Error;
      const message = lastError.message.toLowerCase();

      // Rate limit (429) - retry with exponential backoff
      if (message.includes('429') || message.includes('rate limit')) {
        if (i < maxRetries - 1) {
          const delay = Math.pow(2, i) * 1000; // 1s, 2s, 4s
          console.log(`Rate limited. Retrying in ${delay}ms...`);
          await new Promise((resolve) => setTimeout(resolve, delay));
          continue;
        }
      }

      // Model unavailable - try fallback model
      if (message.includes('model') && message.includes('unavailable')) {
        if (i === 0) {
          console.log('Model unavailable, trying fallback...');
          model = '@cf/meta/llama-3.2-1b-instruct'; // Faster fallback
          continue;
        }
      }

      // Other errors - throw immediately
      throw error;
    }
  }

  throw lastError!;
}


// ============================================================================
// Token Length Validation
// ============================================================================

/**
 * Validate input length to prevent token limit errors
 * Approximate: 1 token ≈ 4 characters
 */

function estimateTokens(text: string): number {
  return Math.ceil(text.length / 4);
}


// ============================================================================
// System Prompts & Personas
// ============================================================================

const PERSONAS = {
  helpful: 'You are a helpful AI assistant.',
  concise: 'You are a concise AI assistant. Keep responses brief.',
  technical: 'You are a technical AI assistant. Provide detailed, accurate information.',
  creative: 'You are a creative AI assistant. Be imaginative and original.',
};
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method;

    // ============================================================================
    // Basic Text Generation
    // ============================================================================

    // Simple prompt (deprecated pattern, use messages instead)
    if (method === 'POST' && path === '/simple') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          prompt,
        });

        return json({
          success: true,
          response: response.response,
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    // ============================================================================
    // Streaming Text Generation (RECOMMENDED)
    // ============================================================================

    /**
     * Streaming is ESSENTIAL for production:
     * - Prevents buffering large responses in memory
     * - Faster time-to-first-token
     * - Better user experience
     * - Avoids Worker timeout issues
     */
    if (method === 'POST' && path === '/stream') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const stream = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [{ role: 'user', content: prompt }],
          stream: true, // Enable streaming
        });

        return new Response(stream, {
          headers: {
            'content-type': 'text/event-stream',
            'cache-control': 'no-cache',
            connection: 'keep-alive',
          },
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    // ============================================================================
    // Chat Completions with History
    // ============================================================================
    if (method === 'POST' && path === '/chat') {
      try {
        const { messages } = (await request.json()) as {
          messages: Array<{ role: 'system' | 'user' | 'assistant'; content: string }>;
        };

        // Validate messages
        if (!messages || messages.length === 0) {
          return json({ error: 'Messages array is required' }, 400);
        }

        const stream = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages,
          stream: true,
          max_tokens: 512, // Limit response length
        });

        return new Response(stream, {
          headers: { 'content-type': 'text/event-stream' },
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    // ============================================================================
    // Streaming with Custom Parameters
    // ============================================================================
    if (method === 'POST' && path === '/stream/custom') {
      try {
        const { prompt, temperature = 0.7, max_tokens = 512 } = (await request.json()) as {
          prompt: string;
          temperature?: number;
          max_tokens?: number;
        };

        const stream = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [
            {
              role: 'system',
              content: 'You are a helpful AI assistant.',
            },
            {
              role: 'user',
              content: prompt,
            },
          ],
          stream: true,
          max_tokens,
          temperature, // Controls randomness (0.0-1.0)
        });

        return new Response(stream, {
          headers: { 'content-type': 'text/event-stream' },
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    // ============================================================================
    // Structured Output (JSON)
    // ============================================================================

    /**
     * Generate structured JSON output
     * Useful for extracting data, generating schemas, etc.
     */
    if (method === 'POST' && path === '/structured') {
      try {
        const { topic } = (await request.json()) as { topic: string };

        const response = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [
            {
              role: 'system',
              content:
                'You are a helpful assistant that ONLY returns valid JSON. Never include explanations or markdown, just raw JSON.',
            },
            {
              role: 'user',
              content: `Generate a recipe for ${topic}. Return JSON with keys: name, ingredients (array), instructions (array), prepTime (number in minutes)`,
            },
          ],
          max_tokens: 1024,
        });

        // Parse JSON response
        const data = JSON.parse(response.response);

        return json({
          success: true,
          data,
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    // ============================================================================
    // Model Comparison
    // ============================================================================

    /**
     * Compare different models side-by-side
     */
    if (method === 'POST' && path === '/compare') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const models = [
          '@cf/meta/llama-3.1-8b-instruct', // Balanced
          '@cf/meta/llama-3.2-1b-instruct', // Fast
          '@cf/qwen/qwen1.5-14b-chat-awq', // High quality
        ];

        const results = await Promise.all(
          models.map(async (model) => {
            const start = Date.now();
            const response = await env.AI.run(model, {
              messages: [{ role: 'user', content: prompt }],
              max_tokens: 256,
            });
            const duration = Date.now() - start;

            return {
              model,
              response: response.response,
              duration,
            };
          })
        );

        return json({
          success: true,
          results,
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    if (method === 'POST' && path === '/reliable') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await runWithRetry(env.AI, '@cf/meta/llama-3.1-8b-instruct', {
          messages: [{ role: 'user', content: prompt }],
        });

        return json({
          success: true,
          response: response.response,
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    if (method === 'POST' && path === '/validate') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const estimatedTokens = estimateTokens(prompt);
        const maxInputTokens = 2048; // Most models support 2K-128K

        if (estimatedTokens > maxInputTokens) {
          return json(
            {
              success: false,
              error: `Input too long: ${estimatedTokens} tokens (max: ${maxInputTokens})`,
            },
            400
          );
        }

        const response = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [{ role: 'user', content: prompt }],
        });

        return json({
          success: true,
          response: response.response,
          estimatedTokens,
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    if (method === 'POST' && path.startsWith('/persona/')) {
      try {
        const persona = decodeURIComponent(path.split('/')[2] ?? '') as keyof typeof PERSONAS;
        const { prompt } = (await request.json()) as { prompt: string };

        if (!PERSONAS[persona]) {
          return json({ error: 'Invalid persona' }, 400);
        }

        const stream = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [
            { role: 'system', content: PERSONAS[persona] },
            { role: 'user', content: prompt },
          ],
          stream: true,
        });

        return new Response(stream, {
          headers: { 'content-type': 'text/event-stream' },
        });
      } catch (error) {
        return json(
          {
            success: false,
            error: (error as Error).message,
          },
          500
        );
      }
    }

    // ============================================================================
    // Health Check
    // ============================================================================
    if (method === 'GET' && path === '/health') {
      return json({
        status: 'ok',
        timestamp: new Date().toISOString(),
      });
    }

    return json({ error: 'Not found' }, 404);
  },
};
