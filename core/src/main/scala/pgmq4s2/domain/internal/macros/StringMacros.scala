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

import pgmq4s2.domain.internal.Validations
import pgmq4s2.domain.{ QueueName, RoutingKey, TopicPattern }

import scala.reflect.macros.blackbox

private[pgmq4s2] object StringMacros {

  // Extract the single literal part of a StringContext, ensuring no interpolation.
  private def extractLiteral(c: blackbox.Context)(
      args: Seq[c.Expr[Any]],
      interpName: String
  ): String = {
    import c.universe._
    val partTrees: List[Tree] = c.prefix.tree match {
      case Apply(_, List(Apply(_, parts))) => parts
      case _                               =>
        c.abort(c.enclosingPosition, s"""$interpName"..." requires a string literal""")
    }
    val strings = partTrees.collect { case Literal(Constant(s: String)) => s }
    if (strings.size != partTrees.size)
      c.abort(c.enclosingPosition, s"""$interpName"..." requires a string literal""")
    if (args.nonEmpty || strings.size != 1)
      c.abort(c.enclosingPosition, s"""$interpName"..." does not support interpolation""")
    strings.head
  }

  def qImpl(c: blackbox.Context)(args: c.Expr[Any]*): c.Expr[QueueName] = {
    import c.universe._
    val name = extractLiteral(c)(args, "q")
    Validations.queueName(name) match {
      case Right(_) =>
        c.Expr[QueueName](q"_root_.pgmq4s2.domain.QueueName.trusted($name)")
      case Left(msg) =>
        c.abort(c.enclosingPosition, msg)
    }
  }

  def rkImpl(c: blackbox.Context)(args: c.Expr[Any]*): c.Expr[RoutingKey] = {
    import c.universe._
    val key = extractLiteral(c)(args, "rk")
    Validations.routingKey(key) match {
      case Right(_) =>
        c.Expr[RoutingKey](q"_root_.pgmq4s2.domain.RoutingKey.trusted($key)")
      case Left(msg) =>
        c.abort(c.enclosingPosition, msg)
    }
  }

  def tpImpl(c: blackbox.Context)(args: c.Expr[Any]*): c.Expr[TopicPattern] = {
    import c.universe._
    val pattern = extractLiteral(c)(args, "tp")
    Validations.topicPattern(pattern) match {
      case Right(_) =>
        c.Expr[TopicPattern](q"_root_.pgmq4s2.domain.TopicPattern.trusted($pattern)")
      case Left(msg) =>
        c.abort(c.enclosingPosition, msg)
    }
  }
}
