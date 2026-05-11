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

package pgmq4s2.domain.internal.macros

import pgmq4s2.domain.{ BatchSize, Delay, VisibilityTimeout }
import pgmq4s2.domain.pagination.PageSize

import scala.reflect.macros.blackbox

private[pgmq4s2] object IntMacros {

  // c.prefix.tree is `IntXxxOps(<n>)` — extract the wrapped Int literal.
  private def extractLiteralInt(c: blackbox.Context)(methodName: String): Int = {
    import c.universe._
    c.prefix.tree match {
      case Apply(_, List(Literal(Constant(n: Int)))) => n
      case _                                         =>
        c.abort(c.enclosingPosition, s"`$methodName` requires an Int literal")
    }
  }

  def secondsDelayImpl(c: blackbox.Context): c.Expr[Delay] = {
    import c.universe._
    val n = extractLiteralInt(c)("secondsDelay")
    if (n < 0) c.abort(c.enclosingPosition, "Delay must be >= 0")
    else c.Expr[Delay](q"_root_.pgmq4s2.domain.Delay.unsafe(_root_.scala.concurrent.duration.DurationInt($n).seconds)")
  }

  def minutesDelayImpl(c: blackbox.Context): c.Expr[Delay] = {
    import c.universe._
    val n = extractLiteralInt(c)("minutesDelay")
    if (n < 0) c.abort(c.enclosingPosition, "Delay must be >= 0")
    else c.Expr[Delay](q"_root_.pgmq4s2.domain.Delay.unsafe(_root_.scala.concurrent.duration.DurationInt($n).minutes)")
  }

  def secondsVisibilityImpl(c: blackbox.Context): c.Expr[VisibilityTimeout] = {
    import c.universe._
    val n = extractLiteralInt(c)("secondsVisibility")
    if (n < 0) c.abort(c.enclosingPosition, "VisibilityTimeout must be >= 0")
    else
      c.Expr[VisibilityTimeout](
        q"_root_.pgmq4s2.domain.VisibilityTimeout.unsafe(_root_.scala.concurrent.duration.DurationInt($n).seconds)"
      )
  }

  def minutesVisibilityImpl(c: blackbox.Context): c.Expr[VisibilityTimeout] = {
    import c.universe._
    val n = extractLiteralInt(c)("minutesVisibility")
    if (n < 0) c.abort(c.enclosingPosition, "VisibilityTimeout must be >= 0")
    else
      c.Expr[VisibilityTimeout](
        q"_root_.pgmq4s2.domain.VisibilityTimeout.unsafe(_root_.scala.concurrent.duration.DurationInt($n).minutes)"
      )
  }

  def messagesImpl(c: blackbox.Context): c.Expr[BatchSize] = {
    import c.universe._
    val n = extractLiteralInt(c)("messages")
    if (n <= 0) c.abort(c.enclosingPosition, "BatchSize must be positive")
    else c.Expr[BatchSize](q"_root_.pgmq4s2.domain.BatchSize.trusted($n)")
  }

  def pageSizeImpl(c: blackbox.Context): c.Expr[PageSize] = {
    import c.universe._
    val n = extractLiteralInt(c)("pageSize")
    if (n <= 0) c.abort(c.enclosingPosition, "PageSize must be positive")
    else c.Expr[PageSize](q"_root_.pgmq4s2.domain.pagination.PageSize.trusted($n)")
  }
}
