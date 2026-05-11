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

package object syntax {

  implicit class FOps[F[_], A](private val fa: F[A]) extends AnyVal {
    def map[B](f: A => B)(implicit F: Functor[F]): F[B]      = F.map(fa)(f)
    def flatMap[B](f: A => F[B])(implicit F: Monad[F]): F[B] = F.flatMap(fa)(f)
  }

  implicit class ListTraverseOps[A](private val xs: List[A]) extends AnyVal {
    def traverse[F[_], B](f: A => F[B])(implicit F: Monad[F]): F[List[B]] =
      xs.foldRight(F.pure(List.empty[B])) { (a, acc) =>
        F.flatMap(f(a))(b => F.map(acc)(b :: _))
      }
  }

  implicit class OptionTraverseOps[A](private val o: Option[A]) extends AnyVal {
    def traverse[F[_], B](f: A => F[B])(implicit F: Monad[F]): F[Option[B]] = o match {
      case Some(a) => F.map(f(a))(Some(_))
      case None    => F.pure(None)
    }
  }
}
