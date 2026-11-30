/**
 * Cloudflare Workers AI - Image Generation Examples
 *
 * This template demonstrates:
 * - Text-to-image with Flux models (highest quality)
 * - Stable Diffusion XL
 * - Image storage in R2
 * - Base64 and binary responses
 * - Custom prompts and parameters
 */

export interface Env {
  AI: Ai;
  BUCKET?: R2Bucket;
}

// Plain-Worker style (no framework): one fetch handler routes by method
// + path. Hono is not a dependency of this repo — do not reintroduce it.

function json(data: unknown, status = 200): Response {
  return Response.json(data, { status });
}
export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method;

    // ============================================================================
    // Flux - Text-to-Image (Highest Quality)
    // ============================================================================

    /**
     * Flux 1 Schnell - Fast, high-quality image generation
     * Best for: Photorealistic images, detailed artwork
     * Rate limit: 720/min
     */
    if (method === 'POST' && path === '/generate/flux') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const imageStream = await env.AI.run('@cf/black-forest-labs/flux-1-schnell', {
          prompt,
        });

        return new Response(imageStream, {
          headers: { 'content-type': 'image/png' },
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
    // Stable Diffusion XL
    // ============================================================================
    if (method === 'POST' && path === '/generate/sdxl') {
      try {
        const { prompt, num_steps = 20, guidance = 7.5 } = (await request.json()) as {
          prompt: string;
          num_steps?: number;
          guidance?: number;
        };

        const imageStream = await env.AI.run(
          '@cf/stabilityai/stable-diffusion-xl-base-1.0',
          {
            prompt,
            num_steps, // More steps = higher quality, slower
            guidance, // CFG scale: higher = more prompt adherence
          }
        );

        return new Response(imageStream, {
          headers: { 'content-type': 'image/png' },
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
    // DreamShaper (Artistic/Stylized)
    // ============================================================================
    if (method === 'POST' && path === '/generate/dreamshaper') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const imageStream = await env.AI.run('@cf/lykon/dreamshaper-8-lcm', {
          prompt,
        });

        return new Response(imageStream, {
          headers: { 'content-type': 'image/png' },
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
    // Generate and Store in R2
    // ============================================================================
    if (method === 'POST' && path === '/generate/save') {
      try {
        const { prompt, filename } = (await request.json()) as {
          prompt: string;
          filename?: string;
        };

        if (!env.BUCKET) {
          return json({ error: 'R2 bucket not configured' }, 500);
        }

        // Generate image
        const imageStream = await env.AI.run('@cf/black-forest-labs/flux-1-schnell', {
          prompt,
        });

        const imageBytes = await new Response(imageStream).bytes();

        // Generate filename
        const key = filename || `images/${Date.now()}.png`;

        // Store in R2
        await env.BUCKET.put(key, imageBytes, {
          httpMetadata: {
            contentType: 'image/png',
          },
          customMetadata: {
            prompt,
            generatedAt: new Date().toISOString(),
          },
        });

        return json({
          success: true,
          message: 'Image generated and saved',
          key,
          url: `https://your-domain.com/${key}`, // Update with your R2 public URL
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
    // Return Base64 Encoded Image
    // ============================================================================
    if (method === 'POST' && path === '/generate/base64') {
      try {
        const { prompt } = (await request.json()) as { prompt: string };

        const imageStream = await env.AI.run('@cf/black-forest-labs/flux-1-schnell', {
          prompt,
        });

        const imageBytes = await new Response(imageStream).bytes();
        const base64 = btoa(String.fromCharCode(...imageBytes));

        return json({
          success: true,
          image: `data:image/png;base64,${base64}`,
          prompt,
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
    // Image-to-Image (Stable Diffusion)
    // ============================================================================

    /**
     * Transform existing images based on prompts
     * Requires base64-encoded input image
     */
    if (method === 'POST' && path === '/generate/img2img') {
      try {
        const { prompt, image, strength = 0.8 } = (await request.json()) as {
          prompt: string;
          image: string; // Base64 encoded
          strength?: number; // 0.0-1.0, higher = more transformation
        };

        // Decode base64 image to array
        const imageData = Uint8Array.from(atob(image.replace(/^data:image\/\w+;base64,/, '')), (c) =>
          c.charCodeAt(0)
        );

        const result = await env.AI.run('@cf/runwayml/stable-diffusion-v1-5-img2img', {
          prompt,
          image: Array.from(imageData),
          strength,
        });

        return new Response(result, {
          headers: { 'content-type': 'image/png' },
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
    // Batch Generation
    // ============================================================================
    if (method === 'POST' && path === '/generate/batch') {
      try {
        const { prompts } = (await request.json()) as { prompts: string[] };

        if (!prompts || prompts.length === 0) {
          return json({ error: 'prompts array is required' }, 400);
        }

        if (prompts.length > 5) {
          return json({ error: 'Maximum 5 prompts per batch' }, 400);
        }

        const images = await Promise.all(
          prompts.map(async (prompt) => {
            const imageStream = await env.AI.run('@cf/black-forest-labs/flux-1-schnell', {
              prompt,
            });

            const imageBytes = await new Response(imageStream).bytes();
            const base64 = btoa(String.fromCharCode(...imageBytes));

            return {
              prompt,
              image: `data:image/png;base64,${base64}`,
            };
          })
        );

        return json({
          success: true,
          count: images.length,
          images,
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
    // Prompt Enhancement
    // ============================================================================

    /**
     * Use LLM to enhance user prompts for better image quality
     */
    if (method === 'POST' && path === '/generate/enhanced') {
      try {
        const { userPrompt } = (await request.json()) as { userPrompt: string };

        // Step 1: Enhance prompt with LLM
        const enhancement = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [
            {
              role: 'system',
              content:
                'You are a Stable Diffusion prompt expert. Enhance the user prompt for image generation. Add details about style, lighting, quality, composition. Return ONLY the enhanced prompt, no explanations.',
            },
            {
              role: 'user',
              content: userPrompt,
            },
          ],
        });

        const enhancedPrompt = enhancement.response.trim();

        // Step 2: Generate image with enhanced prompt
        const imageStream = await env.AI.run('@cf/black-forest-labs/flux-1-schnell', {
          prompt: enhancedPrompt,
        });

        const imageBytes = await new Response(imageStream).bytes();
        const base64 = btoa(String.fromCharCode(...imageBytes));

        return json({
          success: true,
          originalPrompt: userPrompt,
          enhancedPrompt,
          image: `data:image/png;base64,${base64}`,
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
    // List Generated Images (from R2)
    // ============================================================================
    if (method === 'GET' && path === '/images') {
      try {
        if (!env.BUCKET) {
          return json({ error: 'R2 bucket not configured' }, 500);
        }

        const listed = await env.BUCKET.list({
          prefix: 'images/',
          limit: 100,
        });

        const images = listed.objects.map((obj) => ({
          key: obj.key,
          size: obj.size,
          uploaded: obj.uploaded,
          url: `https://your-domain.com/${obj.key}`,
        }));

        return json({
          success: true,
          count: images.length,
          images,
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
