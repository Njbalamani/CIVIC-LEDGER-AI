import { Link } from "react-router-dom";

export function NotFound() {
  return (
    <div className="notfound">
      <span className="eyebrow">404</span>
      <h1>Page not found</h1>
      <p>The page you requested does not exist or has moved.</p>
      <div className="notfound-actions">
        <Link className="btn btn-primary" to="/">
          Back to dashboard
        </Link>
        <Link className="btn btn-ghost" to="/portal">
          Public portal
        </Link>
      </div>
    </div>
  );
}
