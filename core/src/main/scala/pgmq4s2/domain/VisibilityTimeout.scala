/*
 * Copyright (c) 2026 Matej Cerny
 * Copyright (c) 2026 Ivo Petkovic
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in
 * the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of
 * the Software, and to permit persons to whom the Software is furnished to do so,
 * subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS
 * FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR
 * COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER
 * IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN
 * CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package pgmq4s2.domain

import scala.concurrent.duration._

/** Visibility timeout — how long a read message is hidden from other consumers. */
final class VisibilityTimeout private (val asDuration: FiniteDuration) extends AnyVal {
  def toSeconds: Int = asDuration.toSeconds.toInt
}

object VisibilityTimeout {
  val Zero: VisibilityTimeout = new VisibilityTimeout(Duration.Zero)

  def apply(duration: FiniteDuration): Either[String, VisibilityTimeout] =
    if (duration.toSeconds >= 0) Right(new VisibilityTimeout(duration))
    else Left(s"VisibilityTimeout must be >= 0, got $duration")

  def unsafe(duration: FiniteDuration): VisibilityTimeout = {
    require(duration.toSeconds >= 0, s"VisibilityTimeout must be >= 0, got $duration")
    new VisibilityTimeout(duration)
  }

  private[pgmq4s2] def trusted(duration: FiniteDuration): VisibilityTimeout = new VisibilityTimeout(duration)
}
