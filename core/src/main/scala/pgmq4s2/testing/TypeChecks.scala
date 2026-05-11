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

package pgmq4s2.testing

import scala.language.experimental.{ macros => enableMacros }
import scala.reflect.macros.blackbox

/** Cross-version helper for asserting compile-time DSL behavior.
  *
  * `typeChecks("expr")` returns true if the string expression compiles. Used to verify that the q/rk/tp interpolators
  * and the inline literal extensions correctly accept valid inputs and reject invalid ones at compile time.
  */
object TypeChecks {
  def typeChecks(code: String): Boolean = macro typeChecksImpl

  def typeChecksImpl(c: blackbox.Context)(code: c.Expr[String]): c.Expr[Boolean] = {
    import c.universe._
    val src = code.tree match {
      case Literal(Constant(s: String)) => s
      case _                            =>
        c.abort(c.enclosingPosition, "typeChecks requires a string literal")
    }
    val result =
      try {
        c.typecheck(c.parse(src))
        true
      } catch {
        case _: Throwable => false
      }
    c.Expr[Boolean](q"$result")
  }
}
