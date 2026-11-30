/**
 * Cloudflare Workers AI - Vision Models Examples
 *
 * This template demonstrates:
 * - Llama 3.2 11B Vision Instruct for image understanding
 * - Image captioning and description
 * - Visual question answering
 * - Base64 image encoding
 * - Combining vision + text prompts
 */

export interface Env {
  AI: Ai;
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
    // Image Understanding
    // ============================================================================

    /**
     * Llama 3.2 11B Vision Instruct
     * - Understands images and answers questions
     * - Accepts base64-encoded images
     * - Rate limit: 720/min
     */
    if (method === 'POST' && path === '/vision/understand') {
      try {
        const { image, question = 'What is in this image?' } = (await request.json()) as {
          image: string; // Base64 data URL or base64 string
          question?: string;
        };

        // Ensure image has proper data URL prefix
        const imageUrl = image.startsWith('data:')
          ? image
          : `data:image/png;base64,${image}`;

        const response = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                { type: 'text', text: question },
                { type: 'image_url', image_url: { url: imageUrl } },
              ],
            },
          ],
        });

        return json({
          success: true,
          question,
          answer: response.response,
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
    // Image Captioning
    // ============================================================================
    if (method === 'POST' && path === '/vision/caption') {
      try {
        const { image } = (await request.json()) as { image: string };

        const imageUrl = image.startsWith('data:')
          ? image
          : `data:image/png;base64,${image}`;

        const response = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                {
                  type: 'text',
                  text: 'Generate a detailed caption for this image. Describe what you see, including objects, people, setting, mood, and any notable details.',
                },
                { type: 'image_url', image_url: { url: imageUrl } },
              ],
            },
          ],
        });

        return json({
          success: true,
          caption: response.response,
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
    // Visual Question Answering
    // ============================================================================
    if (method === 'POST' && path === '/vision/qa') {
      try {
        const { image, questions } = (await request.json()) as {
          image: string;
          questions: string[];
        };

        if (!questions || questions.length === 0) {
          return json({ error: 'questions array is required' }, 400);
        }

        const imageUrl = image.startsWith('data:')
          ? image
          : `data:image/png;base64,${image}`;

        // Answer all questions
        const answers = await Promise.all(
          questions.map(async (question) => {
            const response = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
              messages: [
                {
                  role: 'user',
                  content: [
                    { type: 'text', text: question },
                    { type: 'image_url', image_url: { url: imageUrl } },
                  ],
                },
              ],
            });

            return {
              question,
              answer: response.response,
            };
          })
        );

        return json({
          success: true,
          count: answers.length,
          results: answers,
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
    // Image Analysis (Structured Output)
    // ============================================================================
    if (method === 'POST' && path === '/vision/analyze') {
      try {
        const { image } = (await request.json()) as { image: string };

        const imageUrl = image.startsWith('data:')
          ? image
          : `data:image/png;base64,${image}`;

        const response = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                {
                  type: 'text',
                  text: `Analyze this image and return a JSON object with:
      - objects: array of objects detected
      - scene: description of the setting
      - mood: emotional tone
      - colors: dominant colors
      - text: any visible text

      Return ONLY valid JSON, no explanations.`,
                },
                { type: 'image_url', image_url: { url: imageUrl } },
              ],
            },
          ],
        });

        // Parse JSON response
        try {
          const analysis = JSON.parse(response.response);
          return json({
            success: true,
            analysis,
          });
        } catch {
          return json({
            success: true,
            raw: response.response,
          });
        }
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
    // Image Comparison
    // ============================================================================
    if (method === 'POST' && path === '/vision/compare') {
      try {
        const { image1, image2, question = 'What are the differences between these images?' } =
          (await request.json()) as {
            image1: string;
            image2: string;
            question?: string;
          };

        const imageUrl1 = image1.startsWith('data:')
          ? image1
          : `data:image/png;base64,${image1}`;
        const imageUrl2 = image2.startsWith('data:')
          ? image2
          : `data:image/png;base64,${image2}`;

        // Analyze first image
        const analysis1 = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                { type: 'text', text: 'Describe this image in detail.' },
                { type: 'image_url', image_url: { url: imageUrl1 } },
              ],
            },
          ],
        });

        // Analyze second image
        const analysis2 = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                { type: 'text', text: 'Describe this image in detail.' },
                { type: 'image_url', image_url: { url: imageUrl2 } },
              ],
            },
          ],
        });

        // Compare using text generation
        const comparison = await env.AI.run('@cf/meta/llama-3.1-8b-instruct', {
          messages: [
            {
              role: 'user',
              content: `Compare these two images based on their descriptions:

      Image 1: ${analysis1.response}

      Image 2: ${analysis2.response}

      Question: ${question}`,
            },
          ],
        });

        return json({
          success: true,
          image1Description: analysis1.response,
          image2Description: analysis2.response,
          comparison: comparison.response,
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
    // Image Upload from URL
    // ============================================================================

    /**
     * Fetch image from URL, convert to base64, and analyze
     */
    if (method === 'POST' && path === '/vision/url') {
      try {
        const { url, question = 'What is in this image?' } = (await request.json()) as {
          url: string;
          question?: string;
        };

        // Fetch image
        const imageResponse = await fetch(url);
        if (!imageResponse.ok) {
          return json({ error: 'Failed to fetch image' }, 400);
        }

        // Convert to base64
        const imageBytes = await imageResponse.bytes();
        const base64 = btoa(String.fromCharCode(...imageBytes));
        const contentType = imageResponse.headers.get('content-type') || 'image/png';
        const imageUrl = `data:${contentType};base64,${base64}`;

        // Analyze image
        const response = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                { type: 'text', text: question },
                { type: 'image_url', image_url: { url: imageUrl } },
              ],
            },
          ],
        });

        return json({
          success: true,
          sourceUrl: url,
          question,
          answer: response.response,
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
    // Accessibility: Alt Text Generation
    // ============================================================================
    if (method === 'POST' && path === '/vision/alt-text') {
      try {
        const { image } = (await request.json()) as { image: string };

        const imageUrl = image.startsWith('data:')
          ? image
          : `data:image/png;base64,${image}`;

        const response = await env.AI.run('@cf/meta/llama-3.2-11b-vision-instruct', {
          messages: [
            {
              role: 'user',
              content: [
                {
                  type: 'text',
                  text: 'Generate a concise, descriptive alt text for this image for accessibility purposes. Keep it under 125 characters.',
                },
                { type: 'image_url', image_url: { url: imageUrl } },
              ],
            },
          ],
        });

        return json({
          success: true,
          altText: response.response.trim(),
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
