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

import pgmq4s2.domain.internal.Validations

/** Queue name, wrapping a plain `String`.
  *
  * PGMQ enforces a 48-character limit, lowercases names server-side, and forbids `$`, `;`, `'`, and `--`. Uppercase
  * letters are rejected to prevent client/server mismatches. Use [[QueueName.apply]] for validated construction,
  * [[QueueName.unsafe]] when the value is known to be valid, or the `q"..."` string interpolator for compile-time
  * checked literals.
  */
final class QueueName private (val value: String) extends AnyVal {
  private[pgmq4s2] def tableName: String = s"pgmq.q_$value"
  private[pgmq4s2] def archiveName: String = s"pgmq.a_$value"
}

object QueueName {

  def apply(name: String): Either[String, QueueName] =
    Validations.queueName(name).map(_ => new QueueName(name))

  def unsafe(name: String): QueueName = {
    val result = Validations.queueName(name)
    require(result.isRight, result.left.getOrElse(""))
    new QueueName(name)
  }

  private[pgmq4s2] def trusted(name: String): QueueName = new QueueName(name)
}
