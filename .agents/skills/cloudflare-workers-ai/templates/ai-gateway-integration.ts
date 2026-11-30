/**
 * Cloudflare AI Gateway - Integration Examples
 *
 * This template demonstrates:
 * - AI Gateway setup and configuration
 * - Caching AI responses
 * - Logging and analytics
 * - Cost tracking
 * - Rate limiting
 * - Feedback collection
 */

export interface Env {
  AI: Ai;
}

// Plain-Worker style (no framework): one fetch handler routes by method
// + path. Hono is not a dependency of this repo — do not reintroduce it.

function json(data: unknown, status = 200): Response {
  return Response.json(data, { status });
}

async function logAiRequest(
  path: string,
  startedAt: number,
  response: Response,
  env: Env,
): Promise<void> {
  const duration = Date.now() - startedAt;
  const logId = env.AI.aiGatewayLogId;

  // Log to console (or send to analytics service)
  console.log({
    timestamp: new Date().toISOString(),
    path,
    duration,
    logId,
    status: response.status,
  });
}
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method;

    // ============================================================================
    // Basic AI Gateway Usage
    // ============================================================================

    /**
     * Create a gateway at: https://dash.cloudflare.com/ai/ai-gateway
     * Use the gateway ID in your requests
     */
    if (method === 'POST' && path === '/gateway/basic') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: {
              id: 'my-gateway', // Your gateway ID
            },
          }
        );

        // Access log ID for analytics
        const logId = env.AI.aiGatewayLogId;

        return json({
          success: true,
          response: response.response,
          logId, // Use for tracking and feedback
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
    // AI Gateway with Caching
    // ============================================================================

    /**
     * AI Gateway can cache responses to reduce costs
     * Same prompt = cached response (no inference cost)
     */
    if (method === 'POST' && path === '/gateway/cached') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: {
              id: 'my-gateway',
              skipCache: false, // Use cache (default)
            },
          }
        );

        return json({
          success: true,
          response: response.response,
          logId: env.AI.aiGatewayLogId,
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
    // Skip Cache for Dynamic Content
    // ============================================================================
    if (method === 'POST' && path === '/gateway/no-cache') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: {
              id: 'my-gateway',
              skipCache: true, // Always fetch fresh response
            },
          }
        );

        return json({
          success: true,
          response: response.response,
          logId: env.AI.aiGatewayLogId,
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
    // Send Feedback to AI Gateway
    // ============================================================================

    /**
     * Track user satisfaction with AI responses
     * Helps optimize prompts and model selection
     */
    if (method === 'POST' && path === '/gateway/feedback') {
      try {
        const { logId, rating, comment } = (await request.json()) as {
          logId: string;
          rating: number; // 1-5
          comment?: string;
        };

        const gateway = env.AI.gateway('my-gateway');

        await gateway.patchLog(logId, {
          feedback: {
            rating,
            comment,
          },
        });

        return json({
          success: true,
          message: 'Feedback recorded',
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
    // Track Cost Per Request
    // ============================================================================

    /**
     * Monitor neurons usage per request
     * AI Gateway logs show cost breakdown
     */
    if (method === 'POST' && path === '/gateway/track-cost') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const start = Date.now();

        const response = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: {
              id: 'my-gateway',
            },
          }
        );

        const duration = Date.now() - start;
        const logId = env.AI.aiGatewayLogId;

        return json({
          success: true,
          response: response.response,
          metrics: {
            logId,
            duration,
            // Check AI Gateway dashboard for neurons usage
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
    // Multi-Model Gateway
    // ============================================================================

    /**
     * Use different models through the same gateway
     * Compare performance and costs
     */
    if (method === 'POST' && path === '/gateway/multi-model') {
      try {
        const { prompt, model = '@cf/meta/llama-3.1-8b-instruct' } = (await request.json()) as {
          prompt: string;
          model?: string;
        };

        const response = await env.AI.run(
          model,
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: {
              id: 'my-gateway',
            },
          }
        );

        return json({
          success: true,
          model,
          response: response.response,
          logId: env.AI.aiGatewayLogId,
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
    // Streaming with AI Gateway
    // ============================================================================
    if (method === 'POST' && path === '/gateway/stream') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const stream = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
            stream: true,
          },
          {
            gateway: {
              id: 'my-gateway',
            },
          }
        );

        // Log ID available after streaming starts
        const logId = env.AI.aiGatewayLogId;

        return new Response(stream, {
          headers: {
            'content-type': 'text/event-stream',
            'x-ai-gateway-log-id': logId || '',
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
    // Request Analytics Middleware
    // ============================================================================

    /**
     * Log all AI requests for analytics
     */
    if (method === 'POST' && path === '/ai/chat') {
      const requestStart = Date.now();
      const response = await (async (): Promise<Response> => {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: { id: 'my-gateway' },
          }
        );

        return json({
          success: true,
          response: response.response,
        });
      })();
      await logAiRequest(path, requestStart, response, env);
      return response;
    }

    // ============================================================================
    // Rate Limit Protection
    // ============================================================================

    /**
     * AI Gateway provides additional rate limiting
     * Configure in dashboard: https://dash.cloudflare.com/ai/ai-gateway
     */
    if (method === 'POST' && path === '/gateway/rate-limited') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const response = await env.AI.run(
          '@cf/meta/llama-3.1-8b-instruct',
          {
            messages: [{ role: 'user', content: prompt }],
          },
          {
            gateway: {
              id: 'my-gateway',
            },
          }
        );

        return json({
          success: true,
          response: response.response,
        });
      } catch (error) {
        const message = (error as Error).message;

        // Check for rate limit error
        if (message.includes('429') || message.includes('rate limit')) {
          return json(
            {
              success: false,
              error: 'Rate limit exceeded. Please try again later.',
              retryAfter: 60, // seconds
            },
            429
          );
        }

        return json(
          {
            success: false,
            error: message,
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
