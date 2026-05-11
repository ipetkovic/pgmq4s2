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

package pgmq4s2.slick

import _root_.slick.dbio.{ DBIO, DBIOAction, Effect, NoStream }
import pgmq4s2.MonadThrow

import scala.concurrent.ExecutionContext

object SlickInstances {

  // Slick's own `DBIO.sameThreadExecutionContext` is `private[slick]` and not accessible from
  // user code. `ExecutionContext.parasitic` is the Scala 2.13 stdlib equivalent: it runs the
  // continuation synchronously on the calling thread without scheduling, which is what we want
  // for in-transaction DBIO composition.
  private implicit val parasiticEc: ExecutionContext = ExecutionContext.parasitic

  // Internal alias: DBIOAction with the widest declared effect set. Slick's `flatMap` requires
  // its function to return a `DBIOAction[R, NoStream, E <: Effect]`; Scala 2's inference picks
  // `E = Effect` (the upper bound) and refuses our `E = Nothing`-returning function. The cast
  // back to `PgmqDBIO` is safe because slick treats the effect parameter contravariantly and
  // both alternatives describe the same runtime value.
  private type AnyEffectDBIO[A] = DBIOAction[A, NoStream, Effect]

  implicit val pgmqDbioMonadThrow: MonadThrow[PgmqDBIO] = new MonadThrow[PgmqDBIO] {
    def pure[A](a: A): PgmqDBIO[A] = DBIO.successful(a)

    def flatMap[A, B](fa: PgmqDBIO[A])(f: A => PgmqDBIO[B]): PgmqDBIO[B] =
      fa.flatMap(f.asInstanceOf[A => AnyEffectDBIO[B]]).asInstanceOf[PgmqDBIO[B]]

    def raiseError[A](e: Throwable): PgmqDBIO[A] = DBIO.failed(e)

    def handleErrorWith[A](fa: PgmqDBIO[A])(f: Throwable => PgmqDBIO[A]): PgmqDBIO[A] = {
      val recover: scala.util.Try[A] => AnyEffectDBIO[A] = {
        case scala.util.Success(a) => DBIO.successful(a)
        case scala.util.Failure(e) => f(e).asInstanceOf[AnyEffectDBIO[A]]
      }
      fa.asTry.flatMap(recover).asInstanceOf[PgmqDBIO[A]]
    }
  }
}
