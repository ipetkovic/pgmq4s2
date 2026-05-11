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

package pgmq4s2

import _root_.slick.dbio._

package object slick {

  /** DBIO action with `Nothing` as the effect parameter — the contravariant supertype of every effect set, so these
    * actions compose with caller DBIOs of any declared effect (`Effect.Read`, `Effect.Write`, `Effect.All`, ...).
    */
  type PgmqDBIO[A] = DBIOAction[A, NoStream, Effect.All]

  /** `pgmq4s2.MonadThrow` for `PgmqDBIO`. Re-exported here so `import pgmq4s2.slick._` brings it into scope along with
    * `SlickDBIOPgmqClient` / `SlickDBIOPgmqAdmin`. Backed by `SlickInstances.pgmqDbioMonadThrow`.
    */
  implicit val pgmqDbioMonadThrow: MonadThrow[PgmqDBIO] = SlickInstances.pgmqDbioMonadThrow
}
